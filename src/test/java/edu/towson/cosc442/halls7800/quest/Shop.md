# Shop purchase boundary analysis

Scope: `Shop.buy`.

| Input or state | Boundary partitions | Expected behavior |
| --- | --- | --- |
| Item value and stack size | Zero-value item; single item; multi-item stack | Buy price uses the whole stack, applies the configured percentage, and never falls below 1 gold; sell price uses the whole stack and returns 0 for quest items |
| Exposed stock | Read attempt; attempted caller mutation | Stock remains readable in display order, but callers cannot alter the shop's inventory |
| Stock index | Negative; first valid index; last valid index; equal to stock size | Invalid indexes leave purchase state unchanged; valid indexes select an item |
| Gold | One less than price; exact price; more than price | Insufficient funds reject without changes; sufficient funds pay exactly the item price |
| Inventory | Free slot; full with no compatible stack; full with a compatible stack | Purchases fit in a free slot or merge into the matching stack; a full incompatible pack rejects |
| Commit recheck | Payment or inventory insertion fails after preflight | Payment failure has no purchase effects; insertion failure refunds payment and leaves stock and identification unchanged |
| Purchase effects | Rejected versus successful purchase | Rejection preserves gold, stock, inventory, and identification; success deducts gold, removes the selected stock item, adds or merges it, and identifies it |

Tests should cover both sides of the capacity boundary, including the full-pack stack-merge case, so a full inventory is not incorrectly treated as unable to accept any item. Simulated collaborator failures should verify that the commit rechecks do not leave partial purchase effects.

## Shop.sell

| Input or state | Boundary partitions | Expected behavior |
| --- | --- | --- |
| Inventory membership | Item absent; item present | An absent item is rejected without changing gold, inventory, or stock |
| Equipment state | Equipped; not equipped | An equipped item is rejected unchanged; an unequipped item may be sold |
| Sell price | Zero; positive | An item with no sale value is rejected unchanged; a positive-value item is paid for |
| Stack quantity | One; multiple items | The sale credits the value of the whole stack, removes it from inventory, and adds that stack to shop stock |
| Sale effects | Rejected versus successful sale | Rejection preserves player and shop state; success adds gold and transfers the item to stock |

Tests should assert the response and all relevant state after each rejected sale, then verify the exact payment and whole-stack transfer for a successful sale.

## Shop.label

| Item category | Expected behavior |
| --- | --- |
| Potion | Return the true kind name, independent of player identification |
| Scroll | Return the true kind name, independent of player identification |
| Equippable item | Reveal its upgrade state and return its description |
| Other item | Return its regular description |

Test each category branch and assert the reveal side effect for equipment.
