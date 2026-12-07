# ThrowCommandTest

## Boundary-value analysis

| Input or state | Valid partition | Boundary and invalid partition |
| --- | --- | --- |
| Target distance | 1 through `ThrownWeapon.RANGE` (7 tiles), inclusive | 0 is not a distinct monster tile; 8 tiles is out of range |
| Potion stack | Quantity 1 or more; remove exactly one per successful throw | A rejected throw removes 0; quantity 1 removes the stack, quantity 2 leaves quantity 1 |
| Flight | Landing on the selected target applies the potion there | A visible target beyond a non-passable, sight-transparent tile (such as a chasm) makes the potion fall short |
| Potion status | Poison: 6 turns, magnitude 2; confusion: 8 turns; blindness: 10 turns; fire: 4 turns, magnitude 2 | Reapplication follows the current `EffectManager` stacking policy; poison immune and fire immune/wet targets resist their corresponding effects |

## State transitions

| Before | Action | Expected observable result |
| --- | --- | --- |
| Potion in inventory, target in range | Throw | One potion is consumed; target is alerted; it is affected or the potion is wasted; potion is never placed on the floor |
| Potion in inventory, no target in range | Throw | Command is rejected; inventory and turn count are unchanged |
| Potion in inventory, selected target's path blocked | Throw | One potion is consumed; it shatters at the last traversed tile, with no creature effect |
| Harmful potion affects target | Throw | The kind becomes identified; a resisted or beneficial potion does not identify its kind |
