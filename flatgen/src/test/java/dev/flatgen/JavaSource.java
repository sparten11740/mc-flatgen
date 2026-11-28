package dev.flatgen;

import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.DocTrees;
import com.sun.source.util.JavacTask;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * One Java source as the JDK's compiler parses it: its text, its tree and javadoc, and where its comments are and
 * what isn't code (comments, quoted text and text blocks). The tests about the code itself read the sources with it.
 */
record JavaSource(Path path, String text, CompilationUnitTree unit, DocTrees docs, List<Span> comments,
        BitSet notCode) {
    /** The project's src folder, as checked in. */
    static final Path SRC = Path.of(System.getProperty("flatgen.project"), "src");
    /** Every source under it, the tests' too, parsed once for all the tests that read them. */
    static final List<JavaSource> PROJECT = readAll(SRC);

    /** Every source under the folder, the tests' too. */
    static List<JavaSource> readAll(Path folder) {
        List<Path> paths;
        try (Stream<Path> files = Files.walk(folder)) {
            paths = files.filter(path -> path.toString().endsWith(".java")).collect(Collectors.toList());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        try (StandardJavaFileManager files = javac.getStandardFileManager(null, null, StandardCharsets.UTF_8)) {
            JavacTask task = (JavacTask) javac.getTask(null, files, null, List.of("-proc:none"), null,
                    files.getJavaFileObjectsFromPaths(paths));
            DocTrees docs = DocTrees.instance(task);
            List<JavaSource> sources = new ArrayList<>();
            for (CompilationUnitTree unit : task.parse()) {
                sources.add(of(unit, docs));
            }
            return sources;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static JavaSource of(CompilationUnitTree unit, DocTrees docs) throws IOException {
        String text = unit.getSourceFile().getCharContent(true).toString();
        List<Span> comments = new ArrayList<>();
        BitSet notCode = new BitSet(text.length());
        int at = 0;
        while (at < text.length()) {
            int end = endOfNonCode(text, at);
            if (end < 0) {
                at++;
                continue;
            }
            notCode.set(at, end);
            if (text.charAt(at) == '/') {
                comments.add(new Span(at, end));
            }
            at = end;
        }
        return new JavaSource(Path.of(unit.getSourceFile().toUri()), text, unit, docs, comments, notCode);
    }

    /** Where the comment, quoted text or text block starting here ends, or -1 if none starts here. */
    private static int endOfNonCode(String text, int at) {
        if (text.startsWith("//", at)) {
            int lineEnd = text.indexOf('\n', at);
            return lineEnd < 0 ? text.length() : lineEnd;
        }
        if (text.startsWith("/*", at)) {
            return text.indexOf("*/", at + 2) + 2;
        }
        if (text.startsWith("\"\"\"", at)) {
            return closing(text, at + 3, "\"\"\"");
        }
        char letter = text.charAt(at);
        return letter == '"' || letter == '\'' ? closing(text, at + 1, String.valueOf(letter)) : -1;
    }

    /** Just past the first {@code quote} from {@code at} that no backslash escapes. */
    private static int closing(String text, int at, String quote) {
        int index = at;
        while (!text.startsWith(quote, index)) {
            index += text.charAt(index) == '\\' ? 2 : 1;
        }
        return index + quote.length();
    }

    /** The text with everything but code blanked out, its line breaks kept, so that the code stays where it was. */
    String code() {
        StringBuilder code = new StringBuilder(text);
        notCode.stream().filter(index -> text.charAt(index) != '\n').forEach(index -> code.setCharAt(index, ' '));
        return code.toString();
    }

    int lineOf(Tree tree) {
        return (int) unit.getLineMap().getLineNumber(docs.getSourcePositions().getStartPosition(unit, tree));
    }

    int lineAt(int offset) {
        return (int) unit.getLineMap().getLineNumber(offset);
    }

    /** Where something starts and ends in a source's text, as offsets. */
    record Span(int start, int end) {
        boolean contains(long offset) {
            return start <= offset && offset < end;
        }
    }
}
