package dev.flatgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * Every loader opens the same members of the game (F34): the widener lists them in the game's own names, the build
 * makes NeoForge's transformer of it, and Forge 1.20.1's, in the game's intermediate names, names each in a comment.
 */
class AccessListsTest {
    private static final Path TREE = Path.of(System.getProperty("flatgen.project"));

    @Test
    void forgesTransformerOpensWhatTheWidenerOpens() throws IOException {
        Set<String> widened = widened();
        assertFalse(widened.isEmpty());
        assertEquals(widened, transformedOnForge());
    }

    /** The widener's members, each as its owner, name and descriptor. */
    private static Set<String> widened() throws IOException {
        return Files.readAllLines(TREE.resolve("src/main/resources/flatgen.accesswidener")).stream().skip(1)
                .map(line -> line.split("#", 2)[0].trim()).filter(line -> !line.isEmpty())
                .map(line -> line.split("\\s+")).map(parts -> parts[2].replace('/', '.') + " " + parts[3] + parts[4])
                .collect(Collectors.toSet());
    }

    /** Forge 1.20.1's members, each by the name its comment gives. */
    private static Set<String> transformedOnForge() throws IOException {
        return Files.readAllLines(TREE.resolve("src/1.20.1/accesstransformer.cfg")).stream()
                .filter(line -> line.startsWith("public ")).map(AccessListsTest::named).collect(Collectors.toSet());
    }

    private static String named(String line) {
        String[] entry = line.split("#", 2);
        String[] parts = entry[0].trim().split("\\s+");
        return parts[1] + " " + entry[1].trim() + parts[2].substring(parts[2].indexOf('('));
    }
}
