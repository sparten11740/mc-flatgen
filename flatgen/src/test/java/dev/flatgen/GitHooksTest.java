package dev.flatgen;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The repository's git hooks (.githooks), run as git runs them in a repository of their own: each refusal proven on a
 * planted mistake, and what they let through.
 */
class GitHooksTest {
    private static final Path HOOKS = Path.of(System.getProperty("flatgen.project")).resolveSibling(".githooks");
    /** The object id git hands a pre-push hook for a ref that doesn't exist on one side. */
    private static final String NO_OBJECT = "0".repeat(40);

    @TempDir
    Path repository;

    @Test
    void commitMsgTakesAConventionalSubjectAndABody() {
        Run run = commitMsg("# Please enter the commit message", "feat(layers): drag a layer to reorder", "",
                "What changed and why.");
        assertEquals(0, run.exit(), run.output());
    }

    @Test
    void commitMsgTakesAFixupAsItIs() {
        Run run = commitMsg("fixup! feat(layers): drag a layer to reorder");
        assertEquals(0, run.exit(), run.output());
    }

    @Test
    void commitMsgRefusesAnotherSubject() {
        Run run = commitMsg("Drag a layer to reorder", "", "What changed and why.");
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().contains("not a Conventional Commit subject"), run.output());
    }

    @Test
    void commitMsgRefusesAMessageWithoutABody() {
        Run run = commitMsg("feat(layers): drag a layer to reorder", "", "# Please enter the commit message");
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().contains("no body"), run.output());
    }

    @Test
    void commitMsgReadsNothingBelowTheScissors() {
        Run run = commitMsg("# ------------------------ >8 ------------------------", "feat(layers): in the diff", "",
                "Also in the diff.");
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().contains("no subject"), run.output());
    }

    @Test
    void prePushRefusesSourcesSwitchedToAnotherNode() {
        Run run = prePush("refs/heads/main", committed("26.1-fabric"), NO_OBJECT);
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().contains("switched to 26.1-fabric"), run.output());
    }

    @Test
    void prePushRefusesUncommittedChanges() {
        String commit = committed("1.21.1-neoforge");
        write("README.md", "Changed.");
        Run run = prePush("refs/heads/main", commit, NO_OBJECT);
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().contains("uncommitted"), run.output());
    }

    @Test
    void prePushRefusesACommitNotCheckedOut() {
        String older = committed("1.21.1-neoforge");
        write("README.md", "Newer.");
        commit();
        Run run = prePush("refs/heads/main", older, NO_OBJECT);
        assertEquals(1, run.exit(), run.output());
        assertTrue(run.output().contains("isn't what is checked out"), run.output());
    }

    @Test
    void prePushLetsADeletionThroughWithoutBuilding() {
        Run run = prePush("(delete)", NO_OBJECT, committed("26.1-fabric"));
        assertEquals(0, run.exit(), run.output());
    }

    private Run commitMsg(String... lines) {
        write("COMMIT_EDITMSG", String.join("\n", lines) + "\n");
        return run("", hook("commit-msg"), repository.resolve("COMMIT_EDITMSG").toString());
    }

    /** The pre-push hook as git runs it to push one local ref, at this commit, over the remote's at that one. */
    private Run prePush(String localRef, String localCommit, String remoteCommit) {
        String pushed = localRef + " " + localCommit + " refs/heads/main " + remoteCommit + "\n";
        return run(pushed, hook("pre-push"), "origin", "https://example.invalid/flatgen.git");
    }

    /** A new repository of one commit, its sources switched to {@code active} and checked in for 1.21.1-neoforge. */
    private String committed(String active) {
        write("flatgen/stonecutter.gradle.kts", "stonecutter active \"" + active + "\"\n");
        write("settings.gradle.kts", "        vcsVersion = \"1.21.1-neoforge\"\n");
        git("init", "-q");
        return commit();
    }

    /** Commits everything in the repository, returning the commit's id. */
    private String commit() {
        git("add", "-A");
        git("-c", "user.name=Flatgen", "-c", "user.email=tests@flatgen.invalid", "commit", "-q", "--no-verify",
                "--no-gpg-sign", "-m", "test: planted");
        return git("rev-parse", "HEAD").strip();
    }

    /** What a git command printed, failing the test if it failed, so a planted mistake is never a broken setup. */
    private String git(String... arguments) {
        Run run = run("", Stream.concat(Stream.of("git"), Arrays.stream(arguments)).toArray(String[]::new));
        assertEquals(0, run.exit(), run.output());
        return run.output();
    }

    private void write(String path, String text) {
        try {
            Path file = repository.resolve(path);
            Files.createDirectories(file.getParent());
            Files.writeString(file, text);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static String hook(String name) {
        return HOOKS.resolve(name).toString();
    }

    /** Runs a command in the repository with this as its input, free of the git variables of any hook running it. */
    private Run run(String input, String... command) {
        ProcessBuilder builder = new ProcessBuilder(command).directory(repository.toFile()).redirectErrorStream(true);
        builder.environment().keySet().removeIf(name -> name.startsWith("GIT_"));
        try {
            Process process = builder.start();
            try (OutputStream in = process.getOutputStream()) {
                in.write(input.getBytes(UTF_8));
            }
            String output = new String(process.getInputStream().readAllBytes(), UTF_8);
            return new Run(process.waitFor(), output);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    /** How a command ended and what it printed. */
    private record Run(int exit, String output) {
    }
}
