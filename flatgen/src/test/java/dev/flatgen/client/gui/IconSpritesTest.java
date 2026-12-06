package dev.flatgen.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The look's line icons (F35): each the same square, its ink kept inside the same margin, 2 of its 24 units, and
 * reaching at least 14 of them across or down, so that every icon looks as large as the others beside the same words.
 */
class IconSpritesTest {
    private static final Path SPRITES = Path.of(System.getProperty("flatgen.project"),
            "src/main/resources/assets/flatgen/textures/gui/sprites/modern");
    private static final int UNITS = 24;
    private static final int MARGIN = 2;
    private static final int SHORTEST_REACH = 14;

    @Test
    void everyIconIsTheSameSquare() {
        List<BufferedImage> icons = icons().stream().map(IconSpritesTest::read).toList();
        assertFalse(icons.isEmpty());
        int side = icons.get(0).getWidth();
        assertTrue(side % UNITS == 0, "an icon's side is a whole number of pixels per unit");
        for (int index = 0; index < icons.size(); index++) {
            assertEquals(side, icons.get(index).getWidth(), icons().get(index).getFileName().toString());
            assertEquals(side, icons.get(index).getHeight(), icons().get(index).getFileName().toString());
        }
    }

    @Test
    void everyIconKeepsTheMarginAndFillsTheRest() {
        for (Path file : icons()) {
            BufferedImage icon = read(file);
            int perUnit = icon.getWidth() / UNITS;
            int[] ink = inkBounds(icon);
            String name = file.getFileName().toString();
            int margin = MARGIN * perUnit;
            assertTrue(ink[0] >= margin && ink[1] >= margin && ink[2] < icon.getWidth() - margin
                    && ink[3] < icon.getHeight() - margin, name + " keeps its ink inside the margin");
            assertTrue(Math.max(ink[2] - ink[0], ink[3] - ink[1]) + 1 >= SHORTEST_REACH * perUnit,
                    name + " reaches across most of the square");
        }
    }

    /** The leftmost, topmost, rightmost and bottommost pixels with any ink. */
    private static int[] inkBounds(BufferedImage icon) {
        int[] bounds = {icon.getWidth(), icon.getHeight(), -1, -1};
        for (int pixel = 0; pixel < icon.getWidth() * icon.getHeight(); pixel++) {
            int x = pixel % icon.getWidth();
            int y = pixel / icon.getWidth();
            if ((icon.getRGB(x, y) >>> 24) != 0) {
                bounds = new int[] {Math.min(bounds[0], x), Math.min(bounds[1], y), Math.max(bounds[2], x),
                    Math.max(bounds[3], y)};
            }
        }
        return bounds;
    }

    private static List<Path> icons() {
        try (Stream<Path> files = Files.list(SPRITES)) {
            return files.filter(file -> file.getFileName().toString().matches("icon_.*\\.png")).sorted().toList();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static BufferedImage read(Path file) {
        try {
            return ImageIO.read(file.toFile());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
