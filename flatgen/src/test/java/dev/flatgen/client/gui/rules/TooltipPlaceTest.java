package dev.flatgen.client.gui.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** A control's tooltip next to it, never over it, and inside the screen. */
class TooltipPlaceTest {
    @Test
    void putsAControlsTooltipUnderIt() {
        Rect tooltip = TooltipPlace.byControl(new Rect(100, 50, 60, 19), 120, 30, 640, 360);
        assertEquals(50 + 19 + 2 * TooltipPlace.GAP, tooltip.y());
        assertEquals(100 + TooltipPlace.GAP, tooltip.x());
    }

    @Test
    void putsItAboveAControlWithNoRoomUnderIt() {
        Rect button = new Rect(560, 330, 70, 19);
        Rect tooltip = TooltipPlace.byControl(button, 120, 30, 640, 360);
        assertEquals(330 - 2 * TooltipPlace.GAP - 30, tooltip.y());
        assertFalse(tooltip.bottom() > button.y());
        assertEquals(640 - 120 - TooltipPlace.GAP, tooltip.x());
    }

    @Test
    void keepsABoxInsideTheScreen() {
        assertEquals(new Rect(TooltipPlace.GAP, TooltipPlace.GAP, 50, 20),
                TooltipPlace.inScreen(new Rect(-10, -10, 50, 20), 640, 360));
    }
}
