package dev.flatgen.packs;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.flatgen.states.rules.StatePack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Packs written into a folder of packs in place of earlier ones of their kind, and deleted again. */
class PackFoldersTest {
    private static final Map<String, String> FILES = Map.of("pack.mcmeta", "{}",
            "data/flatgen/worldgen/biome/plains.json", "{\"a\": 1}");

    @Test
    void replacesGeneratedPacksWithoutTouchingSimilarlyNamedPlayerPacks(@TempDir Path packs) throws IOException {
        write(packs.resolve("flatgen-0123456789ab/pack.mcmeta"), "{}");
        write(packs.resolve("flatgen-superflat-0123456789ab/pack.mcmeta"), "{}");
        write(packs.resolve("flatgen-custom/pack.mcmeta"), "{}");
        write(packs.resolve("flatgen-superflat-player.zip"), "mine");
        PackFolders.replace(packs, StatePack::isFolder, "flatgen-123456789abc", FILES);
        assertEquals(List.of("flatgen-123456789abc", "flatgen-custom", "flatgen-superflat-player.zip"), names(packs));
    }

    @Test
    void writesAPackInPlaceOfTheEarlierOnesOfItsPrefixAlone(@TempDir Path packs) throws IOException {
        write(packs.resolve("flatgen-old/data/flatgen/worldgen/biome/old.json"), "{}");
        write(packs.resolve("other/pack.mcmeta"), "{}");
        PackFolders.replace(packs, name -> name.startsWith("flatgen-"), "flatgen-new", FILES);
        assertEquals(List.of("flatgen-new", "other"), names(packs));
        Path biome = packs.resolve("flatgen-new/data/flatgen/worldgen/biome/plains.json");
        assertEquals("{\"a\": 1}", Files.readString(biome));
        assertEquals("{}", Files.readString(packs.resolve("flatgen-new/pack.mcmeta")));
    }

    @Test
    void deletesThePacksOfItsPrefixAlone(@TempDir Path packs) throws IOException {
        write(packs.resolve("flatgen-a/pack.mcmeta"), "{}");
        write(packs.resolve("flatgen-b/data/x.json"), "{}");
        write(packs.resolve("other/pack.mcmeta"), "{}");
        PackFolders.delete(packs, name -> name.startsWith("flatgen-"));
        assertEquals(List.of("other"), names(packs));
    }

    @Test
    void writesIntoAFolderWithoutPacks(@TempDir Path packs) throws IOException {
        PackFolders.replace(packs, name -> name.startsWith("flatgen-"), "flatgen-new", FILES);
        assertEquals(List.of("flatgen-new"), names(packs));
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static List<String> names(Path packs) throws IOException {
        try (Stream<Path> found = Files.list(packs)) {
            return found.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }
}
