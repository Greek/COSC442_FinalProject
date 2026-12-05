package edu.towson.cosc442.halls7800.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import edu.towson.cosc442.halls7800.world.Floor;
import edu.towson.cosc442.halls7800.world.FloorParser;
import edu.towson.cosc442.halls7800.world.Position;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AsciiRendererTest {

    @Test
    void rendersTerrainRowsWithoutPlayerOrTrailingNewline() {
        Floor floor = FloorParser.parse("Test", 1,
                "#####",
                "#@+S#",
                "#~.>#",
                "#####");

        assertEquals("#####\n#.+##\n#~.>#\n#####",
                AsciiRenderer.render(floor, null, false));
    }

    @Test
    void fogHidesUnexploredTilesAndOnlyShowsOverlaysOnVisibleTiles() {
        Floor floor = FloorParser.parse("Test", 1,
                "#####",
                "#@..#",
                "#...#",
                "#####");
        floor.updateVisibility(Set.of(
                new Position(1, 1),
                new Position(2, 1),
                new Position(3, 1),
                new Position(2, 2)));
        floor.updateVisibility(Set.of(new Position(3, 1), new Position(2, 2)));
        Map<Position, Character> overlays = Map.of(
                new Position(2, 1), 'M',
                new Position(3, 1), 'I',
                new Position(2, 2), 'C',
                new Position(1, 2), 'X');

        assertEquals("     \n ..I \n @C  \n     ",
                AsciiRenderer.render(floor, new Position(1, 2), true, overlays));
    }

    @Test
    void overlaysReplaceTerrainButPlayerMarkerIsDrawnLastWithoutFog() {
        Floor floor = FloorParser.parse("Test", 1,
                "#####",
                "#@..#",
                "#...#",
                "#####");
        Map<Position, Character> overlays = Map.of(
                new Position(1, 1), 'M',
                new Position(2, 1), 'I',
                new Position(3, 2), 'X');

        assertEquals("#####\n#M@.#\n#..X#\n#####",
                AsciiRenderer.render(floor, new Position(2, 1), false, overlays));
    }
}
