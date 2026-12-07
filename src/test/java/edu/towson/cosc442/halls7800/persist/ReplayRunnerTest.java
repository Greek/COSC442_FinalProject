package edu.towson.cosc442.halls7800.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.engine.CommandResult;
import edu.towson.cosc442.halls7800.engine.Difficulty;
import edu.towson.cosc442.halls7800.engine.GameSession;
import edu.towson.cosc442.halls7800.engine.MoveCommand;
import edu.towson.cosc442.halls7800.engine.SearchCommand;
import edu.towson.cosc442.halls7800.engine.SpawnMemoryLeakOozeCommand;
import edu.towson.cosc442.halls7800.engine.ThrowCommand;
import edu.towson.cosc442.halls7800.engine.WaitCommand;
import edu.towson.cosc442.halls7800.effect.EffectType;
import edu.towson.cosc442.halls7800.gen.GameFactory;
import edu.towson.cosc442.halls7800.item.Potion;
import edu.towson.cosc442.halls7800.world.Direction;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReplayRunnerTest {

    @Test
    void savedRecordReplaysToTheSameState() {
        GameSession original = GameFactory.newGame(2024L, "Ada", Difficulty.GRADUATE);
        for (int i = 0; i < 5; i++) {
            original.submit(new MoveCommand(Direction.EAST));
            original.submit(new SearchCommand());
            original.submit(new WaitCommand());
        }

        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        GameSession restored = ReplayRunner.replay(saved);

        assertEquals(original.turn(), restored.turn());
        assertEquals(original.player().position(), restored.player().position());
        assertEquals(original.render(), restored.render());
    }

    @Test
    void savedRecordIncludesTurnsSpentStunned() {
        GameSession session = GameFactory.newGame(61L, "Ada", Difficulty.GRADUATE);
        session.player().applyEffect(EffectType.STUNNED, 2, 0);

        session.submit(new WaitCommand());

        RunRecord saved = RunRecord.parse(RunRecord.of(session).toText());

        assertTrue(session.player().effects().has(EffectType.STUNNED));
        assertEquals(List.of("W"), saved.actions());
    }

    @Test
    void successfulPotionThrowReplaysToTheSameState() {
        GameSession original = GameFactory.newGame(2025L, "Ada", Difficulty.UNDERGRADUATE);

        assertTrue(original.submit(new SpawnMemoryLeakOozeCommand()).performed());
        int potionSlot = original.player().inventory().indexOf(
                original.player().inventory().ofType(Potion.class).get(0));
        CommandResult throwResult = original.submit(new ThrowCommand(potionSlot));
        assertTrue(throwResult.performed(), throwResult.message());
        assertTrue(throwResult.message().contains("wasted"));

        RunRecord saved = RunRecord.parse(RunRecord.of(original).toText());
        GameSession restored = ReplayRunner.replay(saved);

        assertEquals(List.of("DEBUG_SPAWN_OOZE", "T:" + potionSlot), saved.actions());
        assertEquals(original.recording(), restored.recording());
        assertEquals(original.turn(), restored.turn());
        assertEquals(original.player().position(), restored.player().position());
        assertEquals(original.render(), restored.render());
        assertEquals(original.monsters().size(), restored.monsters().size());
        assertEquals(original.monsters().get(0).position(), restored.monsters().get(0).position());
        assertEquals(original.monsters().get(0).state(), restored.monsters().get(0).state());
        assertTrue(original.player().inventory().ofType(Potion.class).isEmpty());
        assertTrue(restored.player().inventory().ofType(Potion.class).isEmpty());
    }
}
