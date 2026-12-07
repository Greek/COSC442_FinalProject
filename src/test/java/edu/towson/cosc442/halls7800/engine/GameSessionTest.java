package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.towson.cosc442.halls7800.entity.Monster;
import edu.towson.cosc442.halls7800.entity.MonsterType;
import edu.towson.cosc442.halls7800.gen.FixedFloorSource;
import edu.towson.cosc442.halls7800.world.Direction;
import edu.towson.cosc442.halls7800.world.Position;
import edu.towson.cosc442.halls7800.world.Terrain;
import edu.towson.cosc442.halls7800.world.Trap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameSessionTest {

    private GameSession game;

    @BeforeEach
    void setUp() {
        FixedFloorSource source = new FixedFloorSource()
                .add("Hub",
                        "#######",
                        "#@.+.>#",
                        "#######")
                .add("Below",
                        "#####",
                        "#<..#",
                        "#####");
        game = new GameSession(1L, source, "Tester");
    }

    @Test
    void movingIntoOpenFloorTakesATurn() {
        CommandResult result = game.submit(new MoveCommand(Direction.EAST));

        assertTrue(result.performed());
        assertEquals(new Position(2, 1), game.player().position());
        assertEquals(1, game.turn());
    }

    @Test
    void walkingIntoAClosedDoorOpensIt() {
        game.submit(new MoveCommand(Direction.EAST));
        game.submit(new MoveCommand(Direction.EAST));

        assertEquals(Terrain.DOOR_OPEN, game.floor().terrainAt(new Position(3, 1)));
        assertEquals(new Position(2, 1), game.player().position());
    }

    @Test
    void trapdoorCannotDescendPastLivingGuardian() {
        GameSession session = trapdoorSession();
        Monster guardian = new Monster(MonsterType.SPAGHETTI_HYDRA, new Position(4, 1), true);
        session.changeFloor(1);
        session.addMonster(guardian);
        Position trapPosition = new Position(2, 1);
        Trap trapdoor = new Trap(Trap.Type.TRAPDOOR, true);
        session.contents().addTrap(trapPosition, trapdoor);
        int healthBeforeTrap = session.player().hp();

        session.moveCreature(session.player(), trapPosition);

        assertEquals(1, session.depth());
        assertEquals(healthBeforeTrap - 3, session.player().hp());
        assertTrue(guardian.isAlive());
        assertTrue(!trapdoor.isHidden());
    }

    @Test
    void trapdoorStillDescendsWhenNoGuardianIsAlive() {
        GameSession session = trapdoorSession();
        session.changeFloor(1);
        Position trapPosition = new Position(2, 1);
        session.contents().addTrap(trapPosition, new Trap(Trap.Type.TRAPDOOR, true));

        session.moveCreature(session.player(), trapPosition);

        assertEquals(2, session.depth());
    }

    private static GameSession trapdoorSession() {
        FixedFloorSource source = new FixedFloorSource()
                .add("Hub", "#######", "#@.+.>#", "#######")
                .add("First", "#######", "#<...>#", "#######")
                .add("Second", "#######", "#<...>#", "#######")
                .add("Third", "#######", "#<...>#", "#######");
        return new GameSession(1L, source, "Tester");
    }
}
