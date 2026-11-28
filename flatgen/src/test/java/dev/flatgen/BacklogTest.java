package dev.flatgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The backlog's index and its feature files agree on each feature's status, which changes in both in the commit that
 * finishes the feature, and every feature file is in the index.
 */
class BacklogTest {
    private static final Path BACKLOG =
            Path.of(System.getProperty("flatgen.project")).resolveSibling("docs").resolve("backlog");
    /** A feature's row in the index: its file, then its status. */
    private static final Pattern ROW =
            Pattern.compile("^\\| F\\d+ \\| \\[[^\\]]*\\]\\(([^)]+)\\) \\| ([^|]*?) \\|", Pattern.MULTILINE);
    /** A feature file's status, in the line under its title. */
    private static final Pattern STATUS = Pattern.compile("· Status: ([^·\\n]*?) ·");
    /** A feature file's name: its number, then its title. */
    private static final Pattern FEATURE_FILE = Pattern.compile("\\d+-.+\\.md");

    @Test
    void theIndexAndTheFeatureFilesAgree() throws IOException {
        List<String> found = disagreements(BACKLOG);
        assertEquals(List.of(), found, String.join("\n", found));
    }

    @Test
    void findsAStatusChangedOnlyInTheIndexAndAFileMissingFromIt(@TempDir Path backlog) throws IOException {
        Files.writeString(backlog.resolve("README.md"), String.join("\n",
                "| ID | Feature | Status | Depends on |",
                "|---|---|---|---|",
                "| F01 | [Customize opens Flatgen](01-customize-hook.md) | done | F00 |",
                ""));
        Files.writeString(backlog.resolve("01-customize-hook.md"),
                "# F01 Customize opens Flatgen\n\nMilestone: M0 · Release: v1 · Status: doing · Depends on: F00\n");
        Files.writeString(backlog.resolve("02-preset-model.md"), "# F02 Preset model\n");
        assertEquals(List.of("01-customize-hook.md: done in the index, doing in its file",
                "02-preset-model.md: not in the index"), disagreements(backlog));
    }

    /** Each feature whose status differs between the index and its file, and each feature file the index lacks. */
    private static List<String> disagreements(Path backlog) throws IOException {
        List<String> found = new ArrayList<>();
        Set<String> listed = new HashSet<>();
        Matcher row = ROW.matcher(Files.readString(backlog.resolve("README.md")));
        while (row.find()) {
            String file = row.group(1);
            String inIndex = row.group(2).strip();
            String inFile = status(Files.readString(backlog.resolve(file)));
            if (!inIndex.equals(inFile)) {
                found.add(file + ": " + inIndex + " in the index, " + inFile + " in its file");
            }
            listed.add(file);
        }
        featureFiles(backlog).stream()
                .filter(file -> !listed.contains(file))
                .map(file -> file + ": not in the index")
                .forEach(found::add);
        return found;
    }

    private static String status(String featureFile) {
        Matcher status = STATUS.matcher(featureFile);
        return status.find() ? status.group(1).strip() : "no status";
    }

    private static List<String> featureFiles(Path backlog) throws IOException {
        try (Stream<Path> files = Files.list(backlog)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> FEATURE_FILE.matcher(name).matches())
                    .sorted()
                    .collect(Collectors.toList());
        }
    }
}
