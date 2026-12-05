package edu.towson.cosc442.halls7800.engine;

import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.item.Potion;

/**
 * Debug command that gives the player a shielding potion.
 */
public final class GrantShieldCommand implements Command {

    @Override
    public String encode() {
        return "DEBUG_SHIELD";
    }

    @Override
    public CommandResult execute(GameSession session) {
        Player player = session.player();
        if (!player.inventory().add(new Potion(Potion.Kind.SHIELDING, 1))) {
            return CommandResult.rejected("Your pack is full.");
        }
        return CommandResult.acted(player.actionCost(), "You receive a potion of shielding.");
    }
}
