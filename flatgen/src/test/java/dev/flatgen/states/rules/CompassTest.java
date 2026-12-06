package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The compass point a layer's facing or rotation is said by. */
class CompassTest {
    @Test
    void facingIsEveryFourthPointFromNorth() {
        assertEquals(Optional.of(0), Compass.point("facing", "north"));
        assertEquals(Optional.of(4), Compass.point("facing", "east"));
        assertEquals(Optional.of(8), Compass.point("facing", "south"));
        assertEquals(Optional.of(12), Compass.point("facing", "west"));
    }

    @Test
    void upAndDownHaveNoPoint() {
        assertEquals(Optional.empty(), Compass.point("facing", "up"));
        assertEquals(Optional.empty(), Compass.point("facing", "down"));
    }

    @Test
    void rotationStartsInTheSouthAndTurnsClockwise() {
        assertEquals(Optional.of(8), Compass.point("rotation", "0"));
        assertEquals(Optional.of(12), Compass.point("rotation", "4"));
        assertEquals(Optional.of(0), Compass.point("rotation", "8"));
        assertEquals(Optional.of(2), Compass.point("rotation", "10"));
        assertEquals(Optional.of(7), Compass.point("rotation", "15"));
        assertEquals(Optional.empty(), Compass.point("rotation", "16"));
    }

    @Test
    void otherPropertiesHaveNoPoint() {
        assertEquals(Optional.empty(), Compass.point("axis", "x"));
    }

    @Test
    void namesCardinalPointsAsFacingsAndTheRestByTheirOwn() {
        assertEquals("flatgen.state.compass.ne", Compass.letters(2));
        assertEquals("flatgen.state.facing.east", Compass.name(4));
        assertEquals("flatgen.state.compass.ne.name", Compass.name(2));
    }
}
