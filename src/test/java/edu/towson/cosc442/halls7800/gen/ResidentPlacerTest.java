package edu.towson.cosc442.halls7800.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import edu.towson.cosc442.halls7800.engine.FloorContents;
import edu.towson.cosc442.halls7800.entity.Npc;
import edu.towson.cosc442.halls7800.world.Position;
import org.junit.jupiter.api.Test;

class ResidentPlacerTest {

    @Test
    void placesAnalyticKolesnikovNextToZombieKidInAtrium() {
        FloorContents contents = new FloorContents();
        ResidentPlacer.placeAtriumResidents(contents);

        Npc zombieKid = contents.npcAt(new Position(2, 14));
        Npc analytic = contents.npcAt(new Position(3, 14));

        assertNotNull(zombieKid);
        assertEquals(Npc.Role.ZOMBIE_KID, zombieKid.role());
        assertNotNull(analytic);
        assertEquals(Npc.Role.ANALYTIC, analytic.role());
        assertEquals("Analytic Kolesnikov", analytic.name());
    }
}
