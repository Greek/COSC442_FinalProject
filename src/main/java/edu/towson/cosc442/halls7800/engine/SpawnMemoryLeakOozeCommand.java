package edu.towson.cosc442.halls7800.engine;

import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.entity.Player;
import edu.towson.cosc442.halls7800.world.Position;

/**
 * Debug command that places a memory-leak ooze in an unoccupied tile beside the player.
 */
public final class SpawnMemoryLeakOozeCommand implements Command {

    @Override
    public String encode() {
        return "DEBUG_SPAWN_OOZE";
    }

    @Override
    public CommandResult execute(GameSession session) {
        Player player = session.player();
        Position position = player.position().neighbors().stream()
                .filter(session.floor()::isPassable)
                .filter(p -> !session.isOccupied(p))
                .findFirst()
                .orElse(null);
        if (position == null) {
            return CommandResult.rejected("There is no room beside you for a memory-leak ooze.");
        }
        session.addMonster(new Monster(MonsterType.MEMORY_LEAK_OOZE, position, false));
        return CommandResult.acted(player.actionCost(), "A memory-leak ooze appears beside you.");
    }
}
