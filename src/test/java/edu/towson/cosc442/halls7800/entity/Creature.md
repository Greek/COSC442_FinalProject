# Creature boundary analysis

Scope: `Creature` construction and mutable state.

| Input or state | Boundary partitions | Expected behavior |
| --- | --- | --- |
| Initial maximum HP | 0 or less; 1; greater than 1 | Non-positive maximum HP is rejected; positive values initialize both maximum HP and current HP to the supplied value |
| Revised maximum HP | 0 or less; 1; less than current HP; equal to or greater than current HP | Non-positive values are rejected; valid values set the maximum and clamp HP without raising it above the new maximum |
| Minimum positive boundaries | Maximum HP of 1; action cost of 1; a verb with a single-character word before a space | Minimum 1 values must remain valid; a one-character word remains in the player/mob grammar path |
| Damage amount | Negative; zero; from 1 through current HP; greater than current HP | Negative and zero lose no HP; damage is capped at current HP and reduces HP by the actual loss |
| Healing amount | Negative; zero; 1 through missing HP; greater than missing HP | Negative and zero restore nothing; healing is capped at missing HP |
| Base action cost | 0 or less; 1; greater than 1 | Non-positive action costs are rejected; positive values are used exactly unless a haste/slow effect adjusts the result |
| Position/name | Null; non-null | Null constructor and setter values are rejected; non-null values are retained |
| Haste and slow | Neither; haste only; slow only; both | Haste halves, slow doubles, haste and slow together cancel to the base cost (bounded to at least 1) |
| Immunity | Fire/poison immune; not immune | Applying burning or poison is resisted for the matching immunity; ordinary effects apply normally |
| Helplessness | Alive sleeping, stunned, or awake | Sleeping or stunned creatures are helpless and have evasion 0; awake creatures retain evasion |

Property-style tests cover random valid HP, damage, healing, and action-cost values, including small and large bounds.
