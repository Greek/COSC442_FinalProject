# GrantShieldCommand boundary analysis

The command adds one shielding potion to the player's inventory. The player's default inventory
capacity is 18 slots, and matching shielding potions stack without requiring another slot.

| Inventory state | Expected behavior |
| --- | --- |
| 0 through 17 slots used, no shielding potion stack | Add one shielding potion and perform the command |
| 18 slots used, no shielding potion stack | Reject the command without changing inventory or using a turn |
| 18 slots used, existing shielding potion stack | Add one potion to the stack and perform the command |

The property test covers every possible used-slot count from 0 through the capacity boundary of
18; a focused test covers the full-pack stack-merge case.
