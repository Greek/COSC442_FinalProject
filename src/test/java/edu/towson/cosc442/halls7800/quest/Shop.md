# Shop purchase boundary analysis

Scope: `Shop.buy`.

| Input or state | Boundary partitions | Expected behavior |
| --- | --- | --- |
| Stock index | Negative; first valid index; last valid index; equal to stock size | Invalid indexes leave purchase state unchanged; valid indexes select an item |
| Gold | One less than price; exact price; more than price | Insufficient funds reject without changes; sufficient funds pay exactly the item price |
| Inventory | Free slot; full with no compatible stack; full with a compatible stack | Purchases fit in a free slot or merge into the matching stack; a full incompatible pack rejects |
| Commit recheck | Payment or inventory insertion fails after preflight | Payment failure has no purchase effects; insertion failure refunds payment and leaves stock and identification unchanged |
| Purchase effects | Rejected versus successful purchase | Rejection preserves gold, stock, inventory, and identification; success deducts gold, removes the selected stock item, adds or merges it, and identifies it |

Tests should cover both sides of the capacity boundary, including the full-pack stack-merge case, so a full inventory is not incorrectly treated as unable to accept any item. Simulated collaborator failures should verify that the commit rechecks do not leave partial purchase effects.
