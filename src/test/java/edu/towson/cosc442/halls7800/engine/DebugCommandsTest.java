package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Inventory;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.Weapon;
import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;

class DebugCommandsTest {

    @Test
    void spawnCommandAddsOozeBesidePlayerAndRoundTripsInReplay() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        SpawnMemoryLeakOozeCommand command = new SpawnMemoryLeakOozeCommand();

        CommandResult result = command.execute(game);

        assertTrue(result.performed());
        assertEquals(1, game.monsters().size());
        assertEquals(MonsterType.MEMORY_LEAK_OOZE, game.monsters().get(0).type());
        assertTrue(game.monsters().get(0).position().isAdjacentTo(game.player().position()));
        assertInstanceOf(SpawnMemoryLeakOozeCommand.class, CommandCodec.decode(command.encode()));
    }

    @Test
    void spawnCommandRejectsWhenAllAdjacentTilesAreBlocked() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "###", "#@#", "###"), "Tester");

        CommandResult result = new SpawnMemoryLeakOozeCommand().execute(game);

        assertFalse(result.performed());
        assertEquals(0, game.monsters().size());
    }

    @Test
    void shieldCommandGivesPotionAndRoundTripsInReplay() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        clearInventory(game);
        GrantShieldCommand command = new GrantShieldCommand();

        CommandResult result = command.execute(game);

        assertTrue(result.performed());
        assertEquals(1, shieldingPotionCount(game));
        assertFalse(game.player().effects().has(EffectType.SHIELDED));
        assertInstanceOf(GrantShieldCommand.class, CommandCodec.decode(command.encode()));
    }

    @Property
    void shieldCommandAddsPotionOnlyWhenPackHasCapacity(
            @ForAll @IntRange(min = 0, max = Inventory.DEFAULT_CAPACITY) int targetSlots) {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        Inventory inventory = game.player().inventory();
        clearInventory(game);
        while (inventory.size() < targetSlots) {
            assertTrue(inventory.add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }
        int before = shieldingPotionCount(game);
        boolean hasCapacity = inventory.canAdd(new Potion(Potion.Kind.SHIELDING, 1));

        CommandResult result = new GrantShieldCommand().execute(game);

        assertEquals(hasCapacity, result.performed());
        assertEquals(before + (result.performed() ? 1 : 0), shieldingPotionCount(game));
    }

    @Test
    void shieldPotionStacksWhenPackIsFull() {
        GameSession game = new GameSession(1L,
                new FixedFloorSource().add("Room", "#####", "#@..#", "#####"), "Tester");
        Inventory inventory = game.player().inventory();
        clearInventory(game);
        Potion shielding = new Potion(Potion.Kind.SHIELDING, 1);
        assertTrue(inventory.add(shielding));
        while (!inventory.isFull()) {
            assertTrue(inventory.add(new Weapon(Weapon.Kind.DAGGER, 0, true)));
        }
        int before = shielding.quantity();

        CommandResult result = new GrantShieldCommand().execute(game);

        assertTrue(result.performed());
        assertEquals(Inventory.DEFAULT_CAPACITY, inventory.size());
        assertEquals(before + 1, shielding.quantity());
    }

    private static int shieldingPotionCount(GameSession game) {
        return game.player().inventory().ofType(Potion.class).stream()
                .filter(potion -> potion.kind() == Potion.Kind.SHIELDING)
                .mapToInt(Potion::quantity)
                .sum();
    }

    private static void clearInventory(GameSession game) {
        game.player().setWeapon(null);
        game.player().setWornArmor(null);
        for (Item item : List.copyOf(game.player().inventory().items())) {
            game.player().inventory().remove(item, item.quantity());
        }
    }
}
