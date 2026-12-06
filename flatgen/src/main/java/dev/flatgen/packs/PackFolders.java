package dev.flatgen.packs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Data packs Flatgen writes as folders into a folder of packs, each of its kinds named with a prefix of its own. */
public final class PackFolders {
    private PackFolders() {
    }

    /**
     * Writes a pack as a folder of this name, each file's text by its path in it, in place of every pack in the folder
     * whose name has the prefix.
     */
    public static void replace(Path packs, String prefix, String name, Map<String, String> files) throws IOException {
        delete(packs, prefix);
        Path root = packs.resolve(name);
        for (Map.Entry<String, String> file : files.entrySet()) {
            Path path = root.resolve(file.getKey());
            Files.createDirectories(path.getParent());
            Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
        }
    }

    /** Deletes every pack in the folder whose name has the prefix. */
    public static void delete(Path packs, String prefix) throws IOException {
        List<Path> found = listed(Files.list(packs)).stream()
                .filter(path -> path.getFileName().toString().startsWith(prefix)).toList();
        for (Path pack : found) {
            deleteAll(listed(Files.walk(pack)));
        }
    }

    /** Deletes the paths, a folder's contents before it. */
    private static void deleteAll(List<Path> paths) throws IOException {
        for (Path path : paths.stream().sorted(Comparator.reverseOrder()).toList()) {
            Files.delete(path);
        }
    }

    /** The paths of a stream of them, which it closes. */
    private static List<Path> listed(Stream<Path> paths) {
        try (paths) {
            return paths.toList();
        }
    }
}
