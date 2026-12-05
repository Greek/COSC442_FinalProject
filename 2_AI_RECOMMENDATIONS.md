# AI Recommendations

**Prompt:** Using the current source code, JUnit tests, coverage results, PIT mutation results, and SpotBugs findings, identify the most important opportunities to improve software quality. Prioritize improvements that address meaningful behavior, weak testing, surviving mutants, or significant static-analysis findings. Recommend specific improvements, explain the evidence supporting each recommendation, and do not make any changes yet.

## Highest-priority opportunities

The fresh run passed all 14 JUnit tests, but JaCoCo reports **30.5% line and 20.6% branch coverage**. PIT reports **9% mutation coverage** (442/5,199 mutants killed), with 4,084 mutations having no coverage and 40% test strength. These results suggest the suite runs reliably, but often doesn’t exercise—or distinguish—the behavior that matters.

1. **Fix and test shop purchase consistency.** In `Shop.buy`, the code charges the player, removes the stock item, and identifies it before checking whether the inventory accepts it. If the pack is full and the item cannot stack, the purchase reports failure but the player has still paid and the item has disappeared. Preflight capacity with `Inventory.canAdd` or roll back all effects on failure. Add focused purchase tests asserting that a failed full-pack purchase leaves gold, stock, and identification unchanged. This is an observable behavior issue, and PIT reports **0% coverage for `Shop`**.

2. **Test dungeon playability, not just reproducibility.** The only generator test checks that the same seed produces the same rendering (`DungeonGeneratorTest`). It doesn’t establish that floors are playable. The generation package has **5% mutation coverage**; `RoomDecorator` has 1% mutation coverage, while `FloorValidator` has 0% mutation coverage. Add tests for reachability, entrances/exits, required rooms, border constraints, and meaningful loot/trap/resident placement across fixed seeds. Test validator failures directly as well as successful generated floors. See `DungeonGenerator` and `FloorValidator`.

3. **Cover creature AI and combat-state transitions.** `MonsterAi`, `BossAi`, `CompanionAi`, and `MonsterAbilities` each have **0% line coverage**; the entity package has only **6% mutation coverage**. These classes govern perception, attacks, fleeing, boss phases, companion behavior, splitting, and theft. Add deterministic scenarios using fixed floors and seeded sessions, with assertions on state and game effects—not just that a turn ran. The `GameSession` tests currently cover movement and door opening, not these interactions.

4. **Test quest and progression rules at their boundaries.** Quest and progression packages each have **1% mutation coverage**; quest has 6% test strength and progression 5%. In particular, `Quest` has 73% line coverage but no mutants killed, while `Experience` and `ScoreCalculator` have no coverage. Add tests for quest state transitions, clamped and lost progress, exactly-once rewards, exploration thresholds, level thresholds, and score contributions for victory, difficulty, and side quests. `Conversations` also has no coverage, leaving its quest/reward handoffs unverified.

5. **Add persistence round-trip and malformed-data tests.** `SaveStore` and `LifetimeStats` have no line coverage, despite handling saved runs and durable totals. Use temporary directories to test save/load, missing files, malformed or older-format data, achievement updates, and statistics aggregation. Persistence has higher consequence than its package-level 19% mutation score suggests because those two classes are untested.

6. **Triage actionable SpotBugs findings rather than treating all warnings alike.** SpotBugs reports 48 priority-2 findings. The three `MS_PKGPROTECT` findings are on the public mutable arrays in `FixedLayouts`; make the layouts inaccessible to outside mutation or expose immutable data. The `DCN_NULLPOINTER_EXCEPTION` finding in `CommandCodec` is a cue to validate null and missing command arguments explicitly rather than using a caught `NullPointerException` as parse control flow. Review the exposed-representation warnings as API-boundary questions; some mutable access is intentional for the game engine, so blanket defensive copies could break ownership semantics. The 24 constructor-throws findings largely reflect validation exceptions and should be assessed individually, not automatically suppressed or refactored.

The UI and audio packages also have zero coverage; where feasible, start with pure input-mapping and layout logic rather than brittle visual tests. PIT also logged eight timed-out mutants, so those results warrant follow-up before treating the mutation score as exhaustive.

Reports: `JaCoCo`, `PIT summary`, `SpotBugs XML`, and `JUnit reports`.

No source changes were made. The existing `AGENTS.md` worktree modification was left untouched.
