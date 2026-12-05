# 3. AI Implementation Plan

**Prompt:** Propose an implementation plan for each recommendations in the list you provided.

## Suggested QA improvements

1. **Add behavior-focused JUnit 5 tests first.** The current suite passes, but has only 14 tests; JaCoCo reports 30.5% line and 20.6% branch coverage. Prioritize cases that protect important behavior:
   - Shop purchases with a full inventory, insufficient gold, invalid stock selection, and stackable items. This would test the failure path in `Shop.buy`.
   - Quest state transitions, rewards, and exploration thresholds in `Quest` and `QuestLog`.
   - Experience-level boundaries and score calculations in `Experience` and `ScoreCalculator`.
   - Save/load and statistics round-trips in `SaveStore` and `LifetimeStats`.

   JUnit’s parameterized tests would help cover boundary values and state combinations without duplicating test code.

2. **Use PIT to guide test design, not just report a score.** Mutation coverage is 9% overall, and is especially low for quest and progression (1%), generation (5%), and entities (6%). Examine surviving mutants in complex behavior such as `RoomDecorator` and the quest state rules; add assertions that would fail if those behaviors changed. Once the baseline improves, consider mutation-score gates for the core logic. PIT also reported timed-out mutants, so check those before treating its score as definitive.

3. **Add property-style tests for procedural generation.** The existing `DungeonGeneratorTest` checks repeatability for one seed, but not whether floors are playable. A property-testing library such as **jqwik** could exercise many seeds and assert invariants: reachable exits, valid room access, legal borders, and deterministic output for a repeated seed. This can also be done with a curated seed table before adding a new dependency.

4. **Cover AI and combat scenarios with deterministic fixtures.** `MonsterAi`, `BossAi`, and `CompanionAi` currently have no coverage. Build focused scenarios with fixed floors and seeded sessions to verify decisions such as waking, chasing, fleeing, boss phase changes, and companion attacks.

5. **Add architecture and static-analysis checks selectively.** SpotBugs already finds useful review targets, including public mutable layout arrays in `FixedLayouts` and malformed-input handling in `CommandCodec`. Triage these findings by whether they represent real risk; many constructor warnings may simply reflect intentional validation. **ArchUnit** could help enforce package boundaries—for example, keeping UI code from depending on mutable engine internals—without adding another broad linter.

6. **Make quality trends visible in CI.** The `quality workflow` already runs JUnit, PIT, and SpotBugs. Consider also publishing the JaCoCo HTML report as a CI artifact and, after raising the baseline, enforcing branch-coverage thresholds on core logic rather than imposing a blanket threshold on JavaFX UI code. For UI behavior, test pure input/layout logic first; **TestFX** is an option for a small number of end-to-end JavaFX smoke tests.

These are recommendations only; I made no code or configuration changes.
