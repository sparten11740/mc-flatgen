package dev.flatgen.client.gui.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

/** Every button pads and lines up its picture, its words and what it carries at its right alike. */
class ButtonLayoutTest {
    /** A line drawing's visible width in an icon's square, as buttons lay it out. */
    private static final int PICTURE = 8;

    @Test
    void putsThePictureAndTheWordsAtTheSamePlacesInEveryButtonHoweverWide() {
        ButtonLayout.Parts narrow = ButtonLayout.layOut(new Rect(100, 0, ButtonLayout.width(PICTURE, 30, 0), 20),
                PICTURE, 30, 0);
        ButtonLayout.Parts wide = ButtonLayout.layOut(new Rect(100, 0, 200, 20), PICTURE, 30, 0);
        assertEquals(100 + ButtonLayout.INSET, narrow.pictureX());
        assertEquals(narrow.pictureX(), wide.pictureX());
        assertEquals(narrow.pictureX() + PICTURE + ButtonLayout.GAP, narrow.wordsX());
        assertEquals(narrow.wordsX(), wide.wordsX());
        assertEquals(30, narrow.wordsWidth());
    }

    @Test
    void sizesAButtonWithTheSameInsetBeforeItsPictureAndAfterItsWords() {
        int width = ButtonLayout.width(PICTURE, 40, 0);
        ButtonLayout.Parts parts = ButtonLayout.layOut(new Rect(0, 0, width, 20), PICTURE, 40, 0);
        assertEquals(parts.pictureX(), width - (parts.wordsX() + parts.wordsWidth()));
        assertEquals(ButtonLayout.width(PICTURE, 40, 0) + ButtonLayout.GAP + 17, ButtonLayout.width(PICTURE, 40, 17));
    }

    @Test
    void keepsWhatAButtonCarriesTheInsetFromItsRightEdgeAfterItsWords() {
        Rect bounds = new Rect(0, 0, 120, 20);
        ButtonLayout.Parts parts = ButtonLayout.layOut(bounds, PICTURE, 40, 17);
        assertEquals(OptionalInt.of(120 - ButtonLayout.INSET - 17), parts.trailingX());
        assertEquals(parts.trailingX().getAsInt() - ButtonLayout.GAP, parts.wordsX() + parts.wordsWidth());
    }

    @Test
    void showsThePictureAloneInTheMiddleOfAButtonTooNarrowForItsWords() {
        ButtonLayout.Parts parts = ButtonLayout.layOut(new Rect(10, 0, 20, 20), PICTURE, 40, 0);
        assertTrue(parts.pictureOnly());
        assertEquals(10 + (20 - PICTURE) / 2, parts.pictureX());
    }
}
