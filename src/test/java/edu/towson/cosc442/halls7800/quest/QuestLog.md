# QuestLog boundary analysis

The Lost Requirements goal is 3 pages. Quest pages are stackable, so progress must use each
matching stack's quantity rather than counting inventory slots.

| Inventory contents | Expected page count |
| --- | --- |
| No requirements-page stack | 0 |
| One matching stack with quantity 1 or 2 | 1 or 2 |
| One matching stack with quantity 3 | 3, making the active quest ready |
| Matching quantity greater than 3 | Count the full quantity; the quest progress itself is capped at 3 |
| Matching pages plus other quest-item kinds | Count only requirements pages |

Quantity must be at least 1, as enforced by `Item`; the quest goal boundary is exactly 3. Tests use
property-style quantities from 1 through 10 and a dialogue flow with one stack of exactly 3 pages.
