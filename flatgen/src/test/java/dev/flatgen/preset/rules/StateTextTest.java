package dev.flatgen.preset.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** A block state written and read as {@code name=value} pairs. */
class StateTextTest {
    @Test
    void writesThePropertiesByName() {
        assertEquals("facing=east,half=top", StateText.write(Map.of("half", "top", "facing", "east")));
        assertEquals("", StateText.write(Map.of()));
    }

    @Test
    void readsWhatItWrites() {
        Map<String, String> state = Map.of("facing", "east", "waterlogged", "true");
        assertEquals(Optional.of(state), StateText.read(StateText.write(state)));
        assertEquals(Optional.of(Map.of("facing", "east")), StateText.read(" facing = east "));
        assertEquals(Optional.of(Map.of()), StateText.read(""));
    }

    @Test
    void refusesWhatIsNotNameEqualsValue() {
        assertEquals(Optional.empty(), StateText.read("facing"));
        assertEquals(Optional.empty(), StateText.read("facing=east,"));
        assertEquals(Optional.empty(), StateText.read("facing=east=west"));
        assertEquals(Optional.empty(), StateText.read("facing=East"));
        assertEquals(Optional.empty(), StateText.read("facing=east,facing=west"));
    }
}
