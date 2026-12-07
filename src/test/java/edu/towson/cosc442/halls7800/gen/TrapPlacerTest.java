package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.towson.cosc442.halls7800.world.Trap;
import org.junit.jupiter.api.Test;

class TrapPlacerTest {

    @Test
    void trapdoorsAreNotGeneratedOnGuardianFloors() {
        assertEquals(0, TrapPlacer.tableFor(3).weightOf(Trap.Type.TRAPDOOR));
        assertEquals(0, TrapPlacer.tableFor(6).weightOf(Trap.Type.TRAPDOOR));
        assertEquals(0, TrapPlacer.tableFor(9).weightOf(Trap.Type.TRAPDOOR));
    }

    @Test
    void trapdoorsRemainAvailableOnOrdinaryFloors() {
        assertEquals(8, TrapPlacer.tableFor(1).weightOf(Trap.Type.TRAPDOOR));
        assertEquals(0, TrapPlacer.tableFor(2).weightOf(Trap.Type.TRAPDOOR));
    }
}
