package edu.towson.cosc442.halls7800.ui;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import edu.towson.cosc442.halls7800.engine.GrantShieldCommand;
import edu.towson.cosc442.halls7800.engine.SpawnMemoryLeakOozeCommand;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

class InputMapperTest {

    @Test
    void debugKeysMapToTheirCommands() {
        assertInstanceOf(SpawnMemoryLeakOozeCommand.class, InputMapper.fromKey(KeyCode.F4));
        assertInstanceOf(GrantShieldCommand.class, InputMapper.fromKey(KeyCode.F5));
    }
}
