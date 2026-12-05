package edu.towson.cosc442.halls7800.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.item.Armor;
import edu.towson.cosc442.halls7800.item.Food;
import edu.towson.cosc442.halls7800.item.Identification;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.ItemGenerator;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.QuestItem;
import edu.towson.cosc442.halls7800.item.Scroll;
import edu.towson.cosc442.halls7800.item.Weapon;
import edu.towson.cosc442.halls7800.util.Rng;
import edu.towson.cosc442.halls7800.util.SplitMixRng;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class ShopTest {

    private static final class RejectingInventory extends Inventory {

        @Override
        public boolean add(Item item) {
            return false;
        }
    }

    private static final class PlayerWithInventory extends Player {
        private final Inventory inventory;

        private PlayerWithInventory(Inventory inventory) {
            super("Tester", new Position(1, 1));
            this.inventory = inventory;
        }

        @Override
        public Inventory inventory() {
            return inventory;
        }
    }

    private static final class PaymentRefusingPlayer extends Player {

        private PaymentRefusingPlayer() {
            super("Tester", new Position(1, 1));
        }

        @Override
        public boolean spendGold(int amount) {
            return false;
        }
    }

    private static Shop newShop() {
        return new Shop(new ItemGenerator(), new SplitMixRng(1L));
    }

    private static Identification newIdentification() {
        return new Identification(new SplitMixRng(2L));
    }

    private static Player newPlayer() {
        return new Player("Tester", new Position(1, 1));
    }

    private static void fillWithDaggers(Player player, int count) {
        for (int i = 0; i < count; i++) {
            assertTrue(player.inventory().add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }
    }

    @Test
    void pricesUseWholeStackAndApplyMinimumPurchasePrice() {
        Potion singlePotion = new Potion(Potion.Kind.HEALING, 1);
        Potion potionStack = new Potion(Potion.Kind.HEALING, 3);
        QuestItem questItem = new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 2);

        assertEquals(45, Shop.buyPrice(singlePotion));
        assertEquals(135, Shop.buyPrice(potionStack));
        assertEquals(1, Shop.buyPrice(questItem));
        assertEquals(15, Shop.sellPrice(singlePotion));
        assertEquals(45, Shop.sellPrice(potionStack));
        assertEquals(0, Shop.sellPrice(questItem));
    }

    @Test
    void stockIsReadOnlyToCallers() {
        Shop shop = newShop();
        Item firstItem = shop.stock().get(0);
        int stockSize = shop.stock().size();

        assertThrows(UnsupportedOperationException.class, () -> shop.stock().remove(0));
        assertEquals(stockSize, shop.stock().size());
        assertSame(firstItem, shop.stock().get(0));
    }

    @Test
    void constructorRemovesCursesAndRevealsGeneratedEquipment() {
        Weapon weapon = new Weapon(Weapon.Kind.DAGGER, -2, false);
        Armor armor = new Armor(Armor.Kind.LEATHER, -1, false);
        ItemGenerator generator = new ItemGenerator() {
            @Override
            public Weapon randomWeapon(int depth, Rng rng) {
                return weapon;
            }

            @Override
            public Armor randomArmor(int depth, Rng rng) {
                return armor;
            }
        };

        Shop shop = new Shop(generator, new SplitMixRng(1L));

        assertSame(weapon, shop.stock().get(9));
        assertEquals(0, weapon.upgrade());
        assertFalse(weapon.isCursed());
        assertTrue(weapon.isKnown());
        assertSame(armor, shop.stock().get(10));
        assertEquals(0, armor.upgrade());
        assertFalse(armor.isCursed());
        assertTrue(armor.isKnown());
    }

    @Test
    void fullPackPurchaseLeavesGoldStockInventoryAndIdentificationUnchanged() {
        Shop shop = newShop();
        Player player = newPlayer();
        fillWithDaggers(player, Inventory.DEFAULT_CAPACITY);
        Item stockItem = shop.stock().get(0);
        int price = Shop.buyPrice(stockItem);
        player.addGold(price);
        Identification identification = newIdentification();
        int stockSize = shop.stock().size();

        assertFalse(identification.isKnown(Potion.Kind.HEALING));
        String message = shop.buy(0, player, identification);

        assertEquals("\"Your pack's full. Even I can't fit more in there.\"", message);
        assertEquals(price, player.gold());
        assertEquals(stockSize, shop.stock().size());
        assertSame(stockItem, shop.stock().get(0));
        assertEquals(Inventory.DEFAULT_CAPACITY, player.inventory().size());
        assertFalse(player.inventory().contains(stockItem));
        assertFalse(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void fullPackCanBuyAnItemThatMergesIntoAnExistingStack() {
        Shop shop = newShop();
        Player player = newPlayer();
        fillWithDaggers(player, Inventory.DEFAULT_CAPACITY - 1);
        Potion healingPotion = new Potion(Potion.Kind.HEALING, 2);
        assertTrue(player.inventory().add(healingPotion));
        Item stockItem = shop.stock().get(0);
        int price = Shop.buyPrice(stockItem);
        player.addGold(price);
        Identification identification = newIdentification();
        int stockSize = shop.stock().size();

        String message = shop.buy(0, player, identification);

        assertEquals("You buy a potion of healing for " + price + " gold.", message);
        assertEquals(0, player.gold());
        assertEquals(stockSize - 1, shop.stock().size());
        assertFalse(shop.stock().contains(stockItem));
        assertEquals(Inventory.DEFAULT_CAPACITY, player.inventory().size());
        assertSame(healingPotion, player.inventory().get(Inventory.DEFAULT_CAPACITY - 1));
        assertEquals(3, healingPotion.quantity());
        assertTrue(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void insufficientGoldLeavesPurchaseStateUnchanged() {
        Shop shop = newShop();
        Player player = newPlayer();
        Item stockItem = shop.stock().get(0);
        int price = Shop.buyPrice(stockItem);
        player.addGold(price - 1);
        Identification identification = newIdentification();
        int stockSize = shop.stock().size();

        String message = shop.buy(0, player, identification);

        assertEquals("\"That's " + price + " gold. Come back when the purse is heavier.\"", message);
        assertEquals(price - 1, player.gold());
        assertEquals(stockSize, shop.stock().size());
        assertSame(stockItem, shop.stock().get(0));
        assertEquals(0, player.inventory().size());
        assertFalse(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void failedPaymentAfterBalanceCheckLeavesPurchaseStateUnchanged() {
        Shop shop = newShop();
        PaymentRefusingPlayer player = new PaymentRefusingPlayer();
        Item stockItem = shop.stock().get(0);
        int price = Shop.buyPrice(stockItem);
        player.addGold(price);
        Identification identification = newIdentification();
        int stockSize = shop.stock().size();

        String message = shop.buy(0, player, identification);

        assertEquals("\"That's " + price + " gold. Come back when the purse is heavier.\"", message);
        assertEquals(price, player.gold());
        assertEquals(stockSize, shop.stock().size());
        assertSame(stockItem, shop.stock().get(0));
        assertEquals(0, player.inventory().size());
        assertFalse(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void failedInventoryInsertionRefundsGoldAndPreservesStock() {
        Shop shop = newShop();
        Player player = new PlayerWithInventory(new RejectingInventory());
        Item stockItem = shop.stock().get(0);
        int price = Shop.buyPrice(stockItem);
        player.addGold(price);
        Identification identification = newIdentification();
        int stockSize = shop.stock().size();

        String message = shop.buy(0, player, identification);

        assertEquals("\"Your pack's full. Even I can't fit more in there.\"", message);
        assertEquals(price, player.gold());
        assertEquals(stockSize, shop.stock().size());
        assertSame(stockItem, shop.stock().get(0));
        assertEquals(0, player.inventory().size());
        assertFalse(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void invalidStockIndexesLeavePurchaseStateUnchanged() {
        Shop shop = newShop();
        Player player = newPlayer();
        Item firstStockItem = shop.stock().get(0);
        int stockSize = shop.stock().size();
        Identification identification = newIdentification();

        assertEquals("Conover shrugs. \"Don't have one of those.\"", shop.buy(-1, player, identification));
        assertEquals("Conover shrugs. \"Don't have one of those.\"",
                shop.buy(stockSize, player, identification));

        assertEquals(0, player.gold());
        assertEquals(stockSize, shop.stock().size());
        assertSame(firstStockItem, shop.stock().get(0));
        assertEquals(0, player.inventory().size());
        assertFalse(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void purchaseAtLastStockIndexSucceeds() {
        Shop shop = newShop();
        Player player = newPlayer();
        int index = shop.stock().size() - 1;
        Item stockItem = shop.stock().get(index);
        int price = Shop.buyPrice(stockItem);
        player.addGold(price);
        Identification identification = newIdentification();
        int stockSize = shop.stock().size();

        String message = shop.buy(index, player, identification);

        assertEquals("You buy " + stockItem.describe(identification) + " for " + price + " gold.", message);
        assertEquals(0, player.gold());
        assertEquals(stockSize - 1, shop.stock().size());
        assertFalse(shop.stock().contains(stockItem));
        assertTrue(player.inventory().contains(stockItem));
        assertTrue(identification.isIdentified(stockItem));
    }

    @Test
    void sellingItemNotInPackLeavesPlayerAndShopUnchanged() {
        Shop shop = newShop();
        Player player = newPlayer();
        player.addGold(7);
        Potion item = new Potion(Potion.Kind.HEALING, 1);
        int stockSize = shop.stock().size();

        String message = shop.sell(item, player, newIdentification());

        assertEquals("\"You don't seem to have that.\"", message);
        assertEquals(7, player.gold());
        assertFalse(player.inventory().contains(item));
        assertEquals(0, player.inventory().size());
        assertEquals(stockSize, shop.stock().size());
    }

    @Test
    void sellingEquippedWeaponLeavesPlayerAndShopUnchanged() {
        Shop shop = newShop();
        Player player = newPlayer();
        Weapon weapon = new Weapon(Weapon.Kind.DAGGER, 0, true);
        assertTrue(player.inventory().add(weapon));
        player.setWeapon(weapon);
        player.addGold(7);
        int stockSize = shop.stock().size();

        String message = shop.sell(weapon, player, newIdentification());

        assertEquals("\"Take it off first, friend.\"", message);
        assertEquals(7, player.gold());
        assertTrue(player.inventory().contains(weapon));
        assertTrue(player.isEquipped(weapon));
        assertEquals(stockSize, shop.stock().size());
    }

    @Test
    void sellingUnpricedQuestItemLeavesPlayerAndShopUnchanged() {
        Shop shop = newShop();
        Player player = newPlayer();
        QuestItem item = new QuestItem(QuestItem.Kind.REQUIREMENTS_PAGE, 2);
        assertTrue(player.inventory().add(item));
        player.addGold(7);
        int stockSize = shop.stock().size();

        String message = shop.sell(item, player, newIdentification());

        assertEquals("\"I couldn't put a price on that.\"", message);
        assertEquals(7, player.gold());
        assertTrue(player.inventory().contains(item));
        assertEquals(stockSize, shop.stock().size());
    }

    @Test
    void sellingStackCreditsItsFullValueAndTransfersItToStock() {
        Shop shop = newShop();
        Player player = newPlayer();
        Potion item = new Potion(Potion.Kind.HEALING, 3);
        assertTrue(player.inventory().add(item));
        player.addGold(7);
        Identification identification = newIdentification();
        identification.learn(Potion.Kind.HEALING);
        int stockSize = shop.stock().size();

        String message = shop.sell(item, player, identification);

        assertEquals("You sell 3 potions of healing for 45 gold.", message);
        assertEquals(52, player.gold());
        assertFalse(player.inventory().contains(item));
        assertEquals(0, player.inventory().size());
        assertEquals(stockSize + 1, shop.stock().size());
        assertSame(item, shop.stock().get(stockSize));
    }

    @Test
    void labelUsesTruePotionNameWithoutIdentifyingIt() {
        Potion potion = new Potion(Potion.Kind.HEALING, 1);
        Identification identification = newIdentification();

        assertFalse(identification.isKnown(Potion.Kind.HEALING));
        assertEquals("potion of healing", Shop.label(potion));
        assertFalse(identification.isKnown(Potion.Kind.HEALING));
    }

    @Test
    void labelUsesTrueScrollName() {
        Scroll scroll = new Scroll(Scroll.Kind.REFACTORING, 1);

        assertEquals("scroll of refactoring", Shop.label(scroll));
    }

    @Test
    void labelRevealsAndDescribesEquippableItems() {
        Weapon weapon = new Weapon(Weapon.Kind.DAGGER, 1, false);

        assertFalse(weapon.isKnown());
        assertEquals("a +1 dagger", Shop.label(weapon));
        assertTrue(weapon.isKnown());
    }

    @Test
    void labelUsesRegularDescriptionForOtherItems() {
        Food food = new Food(Food.Kind.TRAIL_RATION, 1);

        assertEquals("a trail ration", Shop.label(food));
    }
}
