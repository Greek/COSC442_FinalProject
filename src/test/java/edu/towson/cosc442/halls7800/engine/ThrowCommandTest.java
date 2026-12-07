package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.item.Food;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.ThrownWeapon;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;

class ThrowCommandTest {

    private static final Position PLAYER_POSITION = new Position(1, 1);
    private static final Position TARGET_POSITION = new Position(4, 1);

    @Property
    void throwingConsumesExactlyOnePotionFromAnyPositiveStack(@ForAll @IntRange(min = 1, max = 5) int quantity) {
        GameSession game = newGame();
        addMonster(game, MonsterType.GIANT_RAT, TARGET_POSITION);
        Potion potion = addPotion(game, Potion.Kind.POISON, quantity);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        int remaining = game.player().inventory().ofType(Potion.class).stream()
                .filter(stack -> stack.kind() == Potion.Kind.POISON)
                .mapToInt(Item::quantity)
                .sum();
        assertTrue(result.performed());
        assertEquals(quantity - 1, remaining);
        assertTrue(game.itemsAt(TARGET_POSITION).stream().noneMatch(Potion.class::isInstance));
    }

    @Test
    void harmfulPotionsAffectOnlyTheTargetAndIdentifyTheirKind() {
        List<PotionExpectation> cases = List.of(
                new PotionExpectation(Potion.Kind.POISON, EffectType.POISONED, 6, 2),
                new PotionExpectation(Potion.Kind.CONFUSION, EffectType.CONFUSED, 8, 0),
                new PotionExpectation(Potion.Kind.BLINDNESS, EffectType.BLINDED, 10, 0),
                new PotionExpectation(Potion.Kind.LIQUID_FIRE, EffectType.BURNING, 4, 2));

        for (PotionExpectation expected : cases) {
            GameSession game = newGame();
            Monster target = addMonster(game, MonsterType.GIANT_RAT, TARGET_POSITION);
            Monster bystander = addMonster(game, MonsterType.GIANT_RAT, new Position(6, 1));
            if (expected.kind() == Potion.Kind.LIQUID_FIRE) {
                game.floor().setTerrain(TARGET_POSITION, Terrain.TALL_GRASS);
            }
            Potion potion = addPotion(game, expected.kind(), 2);

            CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

            assertTrue(result.performed(), expected.kind().name());
            assertEquals(1, potion.quantity(), expected.kind().name());
            assertEquals(expected.duration(), target.effects().remaining(expected.effect()), expected.kind().name());
            assertEquals(expected.magnitude(), target.effects().magnitude(expected.effect()), expected.kind().name());
            assertTrue(game.identification().isKnown(expected.kind()), expected.kind().name());
            assertTrue(result.message().contains("It was a potion of"), expected.kind().name());
            assertEquals(Monster.State.HUNTING, target.state(), expected.kind().name());
            assertEquals(PLAYER_POSITION, target.lastKnownPlayerPosition(), expected.kind().name());
            assertFalse(bystander.effects().has(expected.effect()), expected.kind().name());
            assertEquals(Monster.State.SLEEPING, bystander.state(), expected.kind().name());
            assertTrue(game.itemsAt(TARGET_POSITION).stream().noneMatch(Potion.class::isInstance));
            if (expected.kind() == Potion.Kind.LIQUID_FIRE) {
                assertEquals(Hazards.FIRE_DURATION, game.contents().fireAt(TARGET_POSITION));
            }
        }
    }

    @Test
    void beneficialPotionIsWastedWithoutBeingIdentified() {
        GameSession game = newGame();
        Monster target = addMonster(game, MonsterType.GIANT_RAT, TARGET_POSITION);
        Potion potion = addPotion(game, Potion.Kind.HASTE, 1);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertTrue(result.message().contains("wasted"));
        assertFalse(game.identification().isKnown(Potion.Kind.HASTE));
        assertTrue(target.effects().isEmpty());
        assertEquals(Monster.State.HUNTING, target.state());
        assertTrue(game.itemsAt(TARGET_POSITION).isEmpty());
    }

    @Test
    void poisonImmunityAndWetnessResistTheirPotionEffects() {
        GameSession poisonGame = newGame();
        Monster poisonImmune = addMonster(poisonGame, MonsterType.MEMORY_LEAK_OOZE, TARGET_POSITION);
        Potion poison = addPotion(poisonGame, Potion.Kind.POISON, 1);

        CommandResult poisonResult = new ThrowCommand(poisonGame.player().inventory().indexOf(poison))
                .execute(poisonGame);

        assertTrue(poisonResult.message().contains("no effect"));
        assertFalse(poisonImmune.effects().has(EffectType.POISONED));
        assertFalse(poisonGame.identification().isKnown(Potion.Kind.POISON));
        assertEquals(Monster.State.HUNTING, poisonImmune.state());

        GameSession immuneFireGame = newGame();
        Monster fireImmune = addMonster(immuneFireGame, MonsterType.FIREWALL_ELEMENTAL, TARGET_POSITION);
        Potion immuneFire = addPotion(immuneFireGame, Potion.Kind.LIQUID_FIRE, 1);

        CommandResult immuneFireResult = new ThrowCommand(immuneFireGame.player().inventory().indexOf(immuneFire))
                .execute(immuneFireGame);

        assertTrue(immuneFireResult.message().contains("no effect"));
        assertFalse(fireImmune.effects().has(EffectType.BURNING));
        assertFalse(immuneFireGame.identification().isKnown(Potion.Kind.LIQUID_FIRE));

        GameSession wetGame = newGame();
        Monster wetTarget = addMonster(wetGame, MonsterType.GIANT_RAT, TARGET_POSITION);
        wetGame.floor().setTerrain(TARGET_POSITION, Terrain.TALL_GRASS);
        wetTarget.applyEffect(EffectType.WET, 5, 0);
        Potion fire = addPotion(wetGame, Potion.Kind.LIQUID_FIRE, 1);

        CommandResult fireResult = new ThrowCommand(wetGame.player().inventory().indexOf(fire)).execute(wetGame);

        assertTrue(fireResult.message().contains("no effect"));
        assertTrue(wetTarget.effects().has(EffectType.WET));
        assertFalse(wetTarget.effects().has(EffectType.BURNING));
        assertFalse(wetGame.identification().isKnown(Potion.Kind.LIQUID_FIRE));
        assertEquals(Hazards.FIRE_DURATION, wetGame.contents().fireAt(TARGET_POSITION));
    }

    @Test
    void repeatedPoisonThrowsUseTheExistingStackingRule() {
        GameSession game = newGame();
        Monster target = addMonster(game, MonsterType.GIANT_RAT, TARGET_POSITION);
        Potion potion = addPotion(game, Potion.Kind.POISON, 2);
        ThrowCommand command = new ThrowCommand(game.player().inventory().indexOf(potion));

        CommandResult first = command.execute(game);
        CommandResult second = command.execute(game);

        assertTrue(first.message().contains("It was a potion of"));
        assertFalse(second.message().contains("It was a potion of"));
        assertEquals(6, target.effects().remaining(EffectType.POISONED));
        assertEquals(4, target.effects().magnitude(EffectType.POISONED));
        assertEquals(-1, game.player().inventory().indexOf(potion));
    }

    @Test
    void potionFallsShortAndShattersBeforeAVisibleTargetBehindAChasm() {
        GameSession game = newGame();
        Position chasm = new Position(3, 1);
        Position targetPosition = new Position(5, 1);
        game.floor().setTerrain(chasm, Terrain.CHASM);
        Monster target = addMonster(game, MonsterType.GIANT_RAT, targetPosition);
        Potion potion = addPotion(game, Potion.Kind.POISON, 1);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertTrue(result.message().contains("falls short"));
        assertFalse(target.effects().has(EffectType.POISONED));
        assertEquals(Monster.State.SLEEPING, target.state());
        assertNull(target.lastKnownPlayerPosition());
        assertTrue(game.itemsAt(new Position(2, 1)).isEmpty());
        assertTrue(game.itemsAt(targetPosition).isEmpty());
        assertEquals(-1, game.player().inventory().indexOf(potion));
        assertFalse(game.identification().isKnown(Potion.Kind.POISON));
    }

    @Test
    void rangeIncludesSevenTilesAndRejectsEight() {
        GameSession inRange = newGame();
        Monster boundaryTarget = addMonster(inRange, MonsterType.GIANT_RAT, new Position(8, 1));
        Potion atLimit = addPotion(inRange, Potion.Kind.HASTE, 1);

        CommandResult boundaryResult = new ThrowCommand(inRange.player().inventory().indexOf(atLimit))
                .execute(inRange);

        assertTrue(boundaryResult.performed());
        assertEquals(Monster.State.HUNTING, boundaryTarget.state());
        assertEquals(-1, inRange.player().inventory().indexOf(atLimit));

        GameSession outOfRange = newGame();
        addMonster(outOfRange, MonsterType.GIANT_RAT, new Position(9, 1));
        Potion beyondLimit = addPotion(outOfRange, Potion.Kind.POISON, 2);
        int slot = outOfRange.player().inventory().indexOf(beyondLimit);

        CommandResult rejected = outOfRange.submit(new ThrowCommand(slot));

        assertFalse(rejected.performed());
        assertTrue(rejected.message().contains("nothing in range"));
        assertEquals(2, beyondLimit.quantity());
        assertEquals(0, outOfRange.turn());
    }

    @Test
    void successfulPotionThrowUsesOneNormalTurnAndConsumesOnePotion() {
        GameSession game = newGame();
        addMonster(game, MonsterType.GIANT_RAT, TARGET_POSITION);
        Potion potion = addPotion(game, Potion.Kind.POISON, 2);
        int slot = game.player().inventory().indexOf(potion);
        int normalCost = game.player().baseActionCost();

        CommandResult result = game.submit(new ThrowCommand(slot));

        assertTrue(result.performed());
        assertEquals(normalCost, result.timeCost());
        assertEquals(1, game.turn());
        assertEquals(1, potion.quantity());
        assertTrue(game.itemsAt(TARGET_POSITION).stream().noneMatch(Potion.class::isInstance));
    }

    @Test
    void thrownDartsStillLandOnTheTarget() {
        GameSession game = newGame();
        addMonster(game, MonsterType.GIANT_RAT, TARGET_POSITION);
        ThrownWeapon darts = new ThrownWeapon(ThrownWeapon.Kind.DART, 2);
        game.player().inventory().add(darts);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(darts)).execute(game);

        assertTrue(result.performed());
        assertEquals(1, darts.quantity());
        assertTrue(game.itemsAt(TARGET_POSITION).stream().anyMatch(ThrownWeapon.class::isInstance));
    }

    @Test
    void thrownDartsStillLandWhereTheirFlightStops() {
        GameSession game = newGame();
        Position chasm = new Position(3, 1);
        Position targetPosition = new Position(5, 1);
        Position landing = new Position(2, 1);
        game.floor().setTerrain(chasm, Terrain.CHASM);
        addMonster(game, MonsterType.GIANT_RAT, targetPosition);
        ThrownWeapon darts = new ThrownWeapon(ThrownWeapon.Kind.DART, 1);
        game.player().inventory().add(darts);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(darts)).execute(game);

        assertTrue(result.performed());
        assertEquals(1, game.itemsAt(landing).size());
        assertTrue(game.itemsAt(landing).get(0) instanceof ThrownWeapon);
        assertTrue(game.messages().lastText().contains("falls short"));
    }

    @Test
    void rejectsMissingAndNonThrowableItems() {
        GameSession game = newGame();

        CommandResult missing = new ThrowCommand(-1).execute(game);
        int foodSlot = game.player().inventory().indexOf(game.player().inventory().ofType(Food.class).get(0));
        CommandResult food = new ThrowCommand(foodSlot).execute(game);

        assertFalse(missing.performed());
        assertTrue(missing.message().contains("don't have"));
        assertFalse(food.performed());
        assertTrue(food.message().contains("isn't made for throwing"));
        assertEquals(0, game.turn());
    }

    @Test
    void targetingRequiresVisibilityAndClearLine() {
        GameSession blind = newGame();
        addMonster(blind, MonsterType.GIANT_RAT, TARGET_POSITION);
        Potion potion = addPotion(blind, Potion.Kind.POISON, 1);
        blind.player().applyEffect(EffectType.BLINDED, 10, 0);
        blind.refreshVisibility();

        CommandResult unseen = new ThrowCommand(blind.player().inventory().indexOf(potion)).execute(blind);

        assertFalse(unseen.performed());
        assertEquals(1, potion.quantity());

        GameSession blocked = newGame();
        Position wall = new Position(3, 1);
        Position targetPosition = new Position(5, 1);
        blocked.floor().setTerrain(wall, Terrain.WALL);
        blocked.floor().revealAll();
        addMonster(blocked, MonsterType.GIANT_RAT, targetPosition);
        Potion blockedPotion = addPotion(blocked, Potion.Kind.POISON, 1);

        CommandResult obstructed = new ThrowCommand(blocked.player().inventory().indexOf(blockedPotion))
                .execute(blocked);

        assertFalse(obstructed.performed());
        assertEquals(1, blockedPotion.quantity());
    }

    @Test
    void emptyProjectilePathFallsBackToThePlayerTile() {
        GameSession game = newGame();
        Monster target = new Monster(MonsterType.GIANT_RAT, PLAYER_POSITION, true);
        game.contents().addMonster(target);
        Potion potion = addPotion(game, Potion.Kind.POISON, 1);

        CommandResult result = new ThrowCommand(game.player().inventory().indexOf(potion)).execute(game);

        assertTrue(result.performed());
        assertTrue(target.effects().has(EffectType.POISONED));
        assertTrue(game.player().inventory().ofType(Potion.class).stream()
                .noneMatch(stack -> stack.kind() == Potion.Kind.POISON));
    }

    @Test
    void noTargetRejectsPotionThrowWithoutConsumingItOrUsingATurn() {
        GameSession game = newGame();
        Potion potion = addPotion(game, Potion.Kind.POISON, 2);

        CommandResult result = game.submit(new ThrowCommand(game.player().inventory().indexOf(potion)));

        assertFalse(result.performed());
        assertEquals(2, potion.quantity());
        assertEquals(0, game.turn());
    }

    private static GameSession newGame() {
        FixedFloorSource source = new FixedFloorSource().add(
                "Test", "#############", "#@.........>#", "#############");
        return new GameSession(7L, source, "Tester");
    }

    private static Monster addMonster(GameSession game, MonsterType type, Position position) {
        Monster monster = new Monster(type, position, true);
        game.addMonster(monster);
        return monster;
    }

    private static Potion addPotion(GameSession game, Potion.Kind kind, int quantity) {
        Potion potion = new Potion(kind, quantity);
        assertTrue(game.player().inventory().add(potion));
        return potion;
    }

    private record PotionExpectation(Potion.Kind kind, EffectType effect, int duration, int magnitude) {
    }
}
