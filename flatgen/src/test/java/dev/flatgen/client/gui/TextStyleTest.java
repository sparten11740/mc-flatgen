package dev.flatgen.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Where a line of text sits in a row (F35), from the font sizes {@code tools/modern_look.py} defines. */
class TextStyleTest {
    private static final Path FONTS = Path.of(System.getProperty("flatgen.project"),
            "src/main/resources/assets/flatgen/font");

    @Test
    void knowsTheSizeEachFontIsDefinedAt() throws IOException {
        for (TextStyle style : TextStyle.values()) {
            String definition = Files.readString(FONTS.resolve(style.fontName() + "_1.json"));
            assertEquals(style.size(), JsonParser.parseString(definition).getAsJsonObject().getAsJsonArray("providers")
                    .get(0).getAsJsonObject().get("size").getAsInt(), style.name());
        }
    }

    @Test
    void putsTheMiddleOfTheCapitalsOnTheMiddleOfTheRow() {
        assertEquals(5, TextStyle.BODY.top(0, 19));
        assertEquals(6, TextStyle.BODY.top(0, 20));
        assertEquals(4, TextStyle.BODY.top(0, 16));
    }

    @Test
    void putsAPictureInTheMiddleOfTheRow() {
        assertEquals(2, TextStyle.BODY.pictureTop(0, 20));
        assertEquals(1, TextStyle.BODY.pictureTop(0, 19));
    }
}
