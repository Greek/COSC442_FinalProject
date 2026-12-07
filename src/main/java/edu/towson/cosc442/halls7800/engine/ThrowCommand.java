package edu.towson.cosc442.halls7800.engine;

import edu.towson.cosc442.halls7800.combat.Combat;
import edu.towson.cosc442.halls7800.effect.EffectManager;
import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.item.Item;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.item.ThrownWeapon;
import edu.towson.cosc442.halls7800.world.LineOfSight;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.List;

/**
 * Throws one missile or potion from a pack slot at the nearest visible monster within range.
 * Missiles land where they hit or stop; potions always shatter.
 *
 * @param slot the pack slot index (0 = 'a')
 */
public record ThrowCommand(int slot) implements Command {

    @Override
    public String encode() {
        return "T:" + slot;
    }

    @Override
    public CommandResult execute(GameSession session) {
        Player player = session.player();
        Item item = player.inventory().get(slot);
        if (item == null) {
            return CommandResult.rejected("You don't have that item.");
        }
        if (!(item instanceof ThrownWeapon) && !(item instanceof Potion)) {
            return CommandResult.rejected("That isn't made for throwing.");
        }
        Monster target = nearestTarget(session);
        if (target == null) {
            return CommandResult.rejected("There is nothing in range to throw at.");
        }
        Item one = player.inventory().removeOne(item);
        List<Position> flight = LineOfSight.trajectory(session.floor(), player.position(), target.position(),
                ThrownWeapon.RANGE);
        Position landing = flight.isEmpty() ? player.position() : flight.get(flight.size() - 1);
        if (one instanceof Potion potion) {
            String message = throwPotion(session, player, potion, target, landing);
            return CommandResult.acted(player.actionCost(), message);
        }
        ThrownWeapon missile = (ThrownWeapon) one;
        if (landing.equals(target.position())) {
            Combat.attackWith(session, player, target, missile.profile(player.accuracy()), true);
            session.placeItem(target.position(), missile);
        } else {
            session.placeItem(landing, missile);
            session.message("The " + missile.name(session.identification()) + " falls short.");
        }
        return CommandResult.acted(player.actionCost());
    }

    private static String throwPotion(GameSession session, Player player, Potion potion, Monster target,
                                      Position landing) {
        String potionName = potion.name(session.identification());
        if (!landing.equals(target.position())) {
            igniteGrass(session, potion, landing);
            return "The " + potionName + " falls short and shatters.";
        }

        target.alert();
        target.setLastKnownPlayerPosition(player.position());
        PotionEffect potionEffect = switch (potion.kind()) {
            case POISON -> new PotionEffect(EffectType.POISONED, 6, 2);
            case CONFUSION -> new PotionEffect(EffectType.CONFUSED, 8, 0);
            case BLINDNESS -> new PotionEffect(EffectType.BLINDED, 10, 0);
            case LIQUID_FIRE -> new PotionEffect(EffectType.BURNING, 4, 2);
            case HEALING, VITALITY, HASTE, SHIELDING, CLEANSING, REGENERATION -> null;
        };
        if (potionEffect == null) {
            return "The " + potionName + " shatters on " + target.object() + " and is wasted.";
        }

        EffectType effect = potionEffect.type();
        EffectManager.Outcome outcome = target.applyEffect(effect, potionEffect.duration(), potionEffect.magnitude());
        igniteGrass(session, potion, landing);
        if (outcome == EffectManager.Outcome.RESISTED) {
            return "The " + potionName + " shatters on " + target.object() + ", but has no effect.";
        }

        Potion.Kind kind = potion.kind();
        boolean newlyKnown = session.identification().learn(kind);
        String effectMessage = target.subject() + " " + target.verb("are") + " " + effect.adjective() + ".";
        String prefix = newlyKnown ? "It was a potion of " + kind.displayName() + "! " : "";
        return prefix + "The " + potionName + " shatters on " + target.object() + ". " + effectMessage;
    }

    private record PotionEffect(EffectType type, int duration, int magnitude) {
    }

    private static void igniteGrass(GameSession session, Potion potion, Position landing) {
        if (potion.kind() == Potion.Kind.LIQUID_FIRE) {
            Hazards.ignite(session, landing);
        }
    }

    /**
     * @param session the game
     * @return the closest visible monster within throwing range with a clear line, or {@code null}
     */
    static Monster nearestTarget(GameSession session) {
        Position from = session.player().position();
        Monster best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (Monster m : session.monsters()) {
            int d = from.distanceTo(m.position());
            if (d <= ThrownWeapon.RANGE && d < bestDistance && session.currentFloor().isVisible(m.position())
                    && LineOfSight.isClear(session.floor(), from, m.position())) {
                best = m;
                bestDistance = d;
            }
        }
        return best;
    }
}
