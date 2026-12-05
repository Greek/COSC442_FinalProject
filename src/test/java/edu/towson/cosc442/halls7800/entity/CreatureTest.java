package edu.towson.cosc442.halls7800.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.combat.AttackProfile;
import edu.towson.cosc442.halls7800.combat.DamageType;
import edu.towson.cosc442.halls7800.effect.EffectManager;
import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.world.Position;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;

class CreatureTest {

    private static final class TestCreature extends Creature {
        private boolean asleep;
        private boolean player;
        private boolean fireImmune;
        private boolean poisonImmune;

        private TestCreature(String name, Position position, int maxHp) {
            super(name, position, maxHp);
        }

        @Override
        public AttackProfile meleeAttack() {
            return AttackProfile.basic(accuracy(), 1, 3, 5, "hit");
        }

        @Override
        protected int act(GameSession session) {
            return actionCost();
        }

        @Override
        public boolean isAsleep() {
            return asleep;
        }

        @Override
        public boolean isPlayer() {
            return player;
        }

        @Override
        public boolean isImmuneTo(DamageType type) {
            return (type == DamageType.FIRE && fireImmune)
                    || (type == DamageType.POISON && poisonImmune);
        }

        private void setTestAccuracy(int value) {
            setBaseAccuracy(value);
        }

        private void setTestEvasion(int value) {
            setBaseEvasion(value);
        }

        private void setTestArmor(int value) {
            setBaseArmor(value);
        }

        private void setTestActionCost(int value) {
            setBaseActionCost(value);
        }
    }

    private static final class BaseCreature extends Creature {
        private BaseCreature(Position position, int maxHp) {
            super("base creature", position, maxHp);
        }

        @Override
        public AttackProfile meleeAttack() {
            return AttackProfile.basic(1, 1, 1, 0, "hit");
        }

        @Override
        protected int act(GameSession session) {
            return actionCost();
        }
    }

    private static TestCreature newCreature(int maxHp) {
        return new TestCreature("giant rat", new Position(2, 3), maxHp);
    }

    @Test
    void constructorValidatesRequiredValues() {
        assertThrows(NullPointerException.class,
                () -> new TestCreature(null, new Position(1, 1), 10));
        assertThrows(NullPointerException.class,
                () -> new TestCreature("rat", null, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new TestCreature("rat", new Position(1, 1), 0));
        assertThrows(IllegalArgumentException.class,
                () -> new TestCreature("rat", new Position(1, 1), -1));
    }

    @Test
    void constructorInitializesIdentityPositionAndHp() {
        TestCreature creature = newCreature(12);

        assertEquals("giant rat", creature.name());
        assertEquals(new Position(2, 3), creature.position());
        assertEquals(12, creature.maxHp());
        assertEquals(12, creature.hp());
        assertTrue(creature.isAlive());
        assertTrue(creature.isActive());
        assertNotNull(creature.effects());
    }

    @Test
    void baseCreatureDefaultsAreUnimmuneAwakeAndNotAPlayer() {
        BaseCreature creature = new BaseCreature(new Position(1, 1), 10);

        assertFalse(creature.isImmuneTo(DamageType.FIRE));
        assertFalse(creature.isImmuneTo(DamageType.POISON));
        assertFalse(creature.isAsleep());
        assertFalse(creature.isPlayer());
        assertEquals("The base creature", creature.subject());
        assertEquals("the base creature", creature.object());
    }

    @Test
    void positionAndMaximumHpRejectNullOrInvalidUpdates() {
        TestCreature creature = newCreature(10);

        assertThrows(NullPointerException.class, () -> creature.setPosition(null));
        assertThrows(IllegalArgumentException.class, () -> creature.setMaxHp(0));

        creature.takeDamage(4);
        creature.setPosition(new Position(8, 9));
        creature.setMaxHp(3);

        assertEquals(new Position(8, 9), creature.position());
        assertEquals(3, creature.maxHp());
        assertEquals(3, creature.hp());
    }

    @Test
    void oneIsTheMinimumValidMaximumHpAndActionCost() {
        TestCreature creature = newCreature(1);

        creature.takeDamage(1);
        creature.setMaxHp(1);
        creature.setTestActionCost(1);

        assertEquals(1, creature.maxHp());
        assertEquals(0, creature.hp());
        assertEquals(1, creature.baseActionCost());
    }

    @Property
    void damageNeverLowersHpBelowZero(
            @ForAll @IntRange(min = 1, max = 100) int maxHp,
            @ForAll @IntRange(min = -100, max = 500) int amount) {
        TestCreature creature = newCreature(maxHp);

        int expectedLost = Math.min(maxHp, Math.max(0, amount));
        assertEquals(expectedLost, creature.takeDamage(amount));
        assertEquals(maxHp - expectedLost, creature.hp());
    }

    @Property
    void healingNeverRaisesHpAboveMaximum(
            @ForAll @IntRange(min = 1, max = 100) int maxHp,
            @ForAll @IntRange(min = 0, max = 100) int startingLoss,
            @ForAll @IntRange(min = -100, max = 500) int amount) {
        TestCreature creature = newCreature(maxHp);
        creature.takeDamage(Math.min(startingLoss, maxHp));

        int hpBefore = creature.hp();
        int expectedGained = Math.min(maxHp - hpBefore, Math.max(0, amount));
        assertEquals(expectedGained, creature.heal(amount));
        assertEquals(hpBefore + expectedGained, creature.hp());
        assertTrue(creature.hp() >= 0);
        assertTrue(creature.hp() <= creature.maxHp());
    }

    @Test
    void setMaxHpAboveCurrentHpKeepsCurrentHpUnchanged() {
        TestCreature creature = newCreature(10);
        creature.takeDamage(7);

        creature.setMaxHp(20);

        assertEquals(20, creature.maxHp());
        assertEquals(3, creature.hp());
    }

    @Test
    void zeroOrNegativeDamageAndHealingHaveNoEffect() {
        TestCreature creature = newCreature(10);

        assertEquals(0, creature.takeDamage(-5));
        assertEquals(10, creature.hp());
        assertEquals(0, creature.takeDamage(0));
        assertEquals(10, creature.hp());
        assertEquals(0, creature.heal(-5));
        assertEquals(10, creature.hp());
        assertEquals(0, creature.heal(0));
        assertEquals(10, creature.hp());
    }

    @Test
    void lethalDamageMarksCreatureInactiveAndToStringReflectsState() {
        TestCreature creature = newCreature(10);

        assertEquals(10, creature.takeDamage(20));
        assertEquals(0, creature.hp());
        assertFalse(creature.isAlive());
        assertFalse(creature.isActive());
        assertEquals(0, creature.takeDamage(1));
        assertEquals("giant rat@(2,3) 0/10", creature.toString());
    }

    @Test
    void combatRatingsAndActionCostIncludeEffects() {
        TestCreature creature = newCreature(10);
        creature.setTestAccuracy(7);
        creature.setTestEvasion(5);
        creature.setTestArmor(3);
        creature.setTestActionCost(10);

        assertEquals(7, creature.accuracy());
        assertEquals(5, creature.evasion());
        assertEquals(3, creature.armor());
        assertEquals(10, creature.actionCost());
        assertEquals(10, creature.baseActionCost());
        assertNotNull(creature.meleeAttack());
        assertNull(creature.rangedAttack());
        assertFalse(creature.isImmuneTo(DamageType.ARCANE));
    }

    @Test
    void actionCostRejectsInvalidValuesAndIsAdjustedByEffects() {
        TestCreature creature = newCreature(10);

        assertThrows(IllegalArgumentException.class, () -> creature.setTestActionCost(0));
        assertThrows(IllegalArgumentException.class, () -> creature.setTestActionCost(-1));

        creature.setTestActionCost(10);
        assertEquals(EffectManager.Outcome.APPLIED,
                creature.applyEffect(EffectType.HASTED, 3, 1));
        assertEquals(5, creature.actionCost());
        assertEquals(EffectManager.Outcome.APPLIED,
                creature.applyEffect(EffectType.SLOWED, 3, 1));
        assertEquals(20, creature.actionCost());
    }

    @Test
    void sleepingAndStunnedCreaturesAreHelplessAndHaveNoEvasion() {
        TestCreature creature = newCreature(10);
        creature.setTestEvasion(6);

        creature.asleep = true;
        assertTrue(creature.isAsleep());
        assertTrue(creature.isHelpless());
        assertEquals(0, creature.evasion());

        creature.asleep = false;
        assertEquals(EffectManager.Outcome.APPLIED,
                creature.applyEffect(EffectType.STUNNED, 2, 1));
        assertTrue(creature.isHelpless());
        assertEquals(0, creature.evasion());

        creature.effects().remove(EffectType.STUNNED);
        assertFalse(creature.isHelpless());
        assertEquals(6, creature.evasion());
    }

    @Test
    void fireAndPoisonImmunitiesResistOnlyTheirMatchingEffects() {
        TestCreature creature = newCreature(10);
        creature.fireImmune = true;
        creature.poisonImmune = true;

        assertEquals(EffectManager.Outcome.RESISTED,
                creature.applyEffect(EffectType.BURNING, 3, 2));
        assertEquals(EffectManager.Outcome.RESISTED,
                creature.applyEffect(EffectType.POISONED, 3, 2));
        assertFalse(creature.effects().has(EffectType.BURNING));
        assertFalse(creature.effects().has(EffectType.POISONED));

        assertEquals(EffectManager.Outcome.APPLIED,
                creature.applyEffect(EffectType.WET, 3, 1));
        assertTrue(creature.effects().has(EffectType.WET));

        TestCreature susceptible = newCreature(10);
        assertEquals(EffectManager.Outcome.APPLIED,
                susceptible.applyEffect(EffectType.BURNING, 3, 2));
        assertEquals(EffectManager.Outcome.APPLIED,
                susceptible.applyEffect(EffectType.POISONED, 3, 2));
        assertTrue(susceptible.effects().has(EffectType.BURNING));
        assertTrue(susceptible.effects().has(EffectType.POISONED));
    }

    @Test
    void messageGrammarUsesPlayerAndCreatureForms() {
        TestCreature player = newCreature(10);
        player.player = true;
        TestCreature monster = newCreature(10);

        assertEquals("You", player.subject());
        assertEquals("you", player.object());
        assertEquals("hit", player.verb("hit"));
        assertEquals("The giant rat", monster.subject());
        assertEquals("the giant rat", monster.object());
        assertEquals("hits", monster.verb("hit"));
        assertEquals("misses", monster.verb("miss"));
        assertEquals("washes", monster.verb("wash"));
        assertEquals("crunches", monster.verb("crunch"));
        assertEquals("mixes", monster.verb("mix"));
        assertEquals("is", monster.verb("are"));
        assertEquals("has", monster.verb("have"));
        assertEquals("hits quickly", monster.verb("hit quickly"));
        assertEquals("bs y", monster.verb("b y"));
        assertEquals(" hits", monster.verb(" hit"));
    }
}
