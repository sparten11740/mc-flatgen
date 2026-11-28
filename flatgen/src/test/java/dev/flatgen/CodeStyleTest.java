package dev.flatgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.sun.source.tree.BlockTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.LambdaExpressionTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.DocTrees;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePathScanner;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The code style every Java source keeps, read from the sources as checked in: each rule lists every line that breaks
 * it, and a planted mistake proves the rule finds what it is meant to.
 */
class CodeStyleTest {
    /** The widest a line may be, in characters. */
    private static final int WIDEST_LINE = 120;
    /** The spaces one level of indentation takes. */
    private static final int INDENT = 4;
    /** How deep a method may nest loops and ifs. */
    private static final int DEEPEST_NESTING = 2;
    /** How a comment Stonecutter reads starts: a condition, or the end of one. */
    private static final List<String> STONECUTTER = List.of("//?", "/*?");

    private static final List<JavaSource> SOURCES =
            JavaSource.readAll(Path.of(System.getProperty("flatgen.project"), "src"));

    @TempDir
    Path plantedFolder;

    @Test
    void readsTheSources() {
        assertFalse(SOURCES.isEmpty(), "found no sources");
    }

    @Test
    void linesFitTheWidth() {
        assertNone(CodeStyleTest::tooWide);
    }

    @Test
    void codeIsIndentedByFourSpaces() {
        assertNone(CodeStyleTest::misindented);
    }

    @Test
    void commentsAreJavadocOrStonecuttersOwn() {
        assertNone(CodeStyleTest::otherComments);
    }

    @Test
    void everyClassHasJavadoc() {
        assertNone(CodeStyleTest::classesWithoutJavadoc);
    }

    @Test
    void methodsNestLoopsAndIfsAtMostTwoDeep() {
        assertNone(CodeStyleTest::nestedTooDeep);
    }

    @Test
    void lambdasPassedToCallsHaveOneStatement() {
        assertNone(CodeStyleTest::longLambdasInCalls);
    }

    @Test
    void findsALineTooWide() {
        JavaSource source = planted(
                "/** Wide. */",
                "class Planted {",
                "    String text = \"" + "x".repeat(WIDEST_LINE) + "\";",
                "}");
        assertEquals(List.of(3), tooWide(source));
    }

    @Test
    void findsCodeIndentedOtherwise() {
        JavaSource source = planted(
                "/** Two spaces. */",
                "class Planted {",
                "  int count;",
                "    String text = \"\"\"",
                "      kept as written",
                "        \"\"\";",
                "}");
        assertEquals(List.of(3), misindented(source));
    }

    @Test
    void findsACommentOfAnotherKind() {
        JavaSource source = planted(
                "/** Commented. */",
                "class Planted {",
                "    //? if fabric {",
                "    /*int fabric;",
                "    *///?}",
                "    int answer = 42; // the answer",
                "    String text = \"// not a comment\";",
                "}");
        assertEquals(List.of(6), otherComments(source));
    }

    @Test
    void findsAClassWithoutJavadoc() {
        JavaSource source = planted(
                "/** Documented. */",
                "class Planted {",
                "    static final class Bare {",
                "    }",
                "",
                "    Runnable task = new Runnable() {",
                "        public void run() {",
                "        }",
                "    };",
                "}");
        assertEquals(List.of(3), classesWithoutJavadoc(source));
    }

    @Test
    void findsLoopsAndIfsNestedThreeDeep() {
        JavaSource source = planted(
                "/** Nested. */",
                "class Planted {",
                "    void walk(int[][] rows, int kind) {",
                "        if (kind == 0) {",
                "            return;",
                "        } else if (kind == 1) {",
                "            return;",
                "        } else if (kind == 2) {",
                "            for (int[] row : rows) {",
                "                while (row.length > 0) {",
                "                    return;",
                "                }",
                "            }",
                "        }",
                "    }",
                "}");
        assertEquals(List.of(10), nestedTooDeep(source));
    }

    @Test
    void findsALambdaOfSeveralStatementsPassedToACall() {
        JavaSource source = planted(
                "/** Lambdas. */",
                "class Planted {",
                "    void run(java.util.List<String> names) {",
                "        names.forEach(name -> {",
                "            name.trim();",
                "            name.strip();",
                "        });",
                "        Runnable kept = () -> {",
                "            names.clear();",
                "            names.clear();",
                "        };",
                "    }",
                "}");
        assertEquals(List.of(4), longLambdasInCalls(source));
    }

    /** Fails listing every line of the sources that breaks the rule, as its file and line number. */
    private static void assertNone(Function<JavaSource, List<Integer>> rule) {
        List<String> found = SOURCES.stream()
                .flatMap(source -> rule.apply(source).stream().map(line -> source.path() + ":" + line))
                .collect(Collectors.toList());
        assertEquals(List.of(), found, String.join("\n", found));
    }

    private static List<Integer> tooWide(JavaSource source) {
        List<String> lines = source.text().lines().collect(Collectors.toList());
        return IntStream.range(0, lines.size())
                .filter(index -> lines.get(index).codePointCount(0, lines.get(index).length()) > WIDEST_LINE)
                .mapToObj(index -> index + 1)
                .collect(Collectors.toList());
    }

    /** Lines starting in code, not inside a comment or text block, whose indentation isn't whole steps of spaces. */
    private static List<Integer> misindented(JavaSource source) {
        List<Integer> found = new ArrayList<>();
        int start = 0;
        for (String line : source.text().split("\n", -1)) {
            if (!line.isBlank() && !source.notCode().get(start) && !indentedBySteps(line)) {
                found.add(source.lineAt(start));
            }
            start += line.length() + 1;
        }
        return found;
    }

    private static boolean indentedBySteps(String line) {
        String indent = line.substring(0, line.length() - line.stripLeading().length());
        return indent.chars().allMatch(letter -> letter == ' ') && indent.length() % INDENT == 0;
    }

    /**
     * Comments other than javadoc and Stonecutter's own: its conditions, and the code it switched off, a block comment
     * right after one of its conditions.
     */
    private static List<Integer> otherComments(JavaSource source) {
        List<Integer> found = new ArrayList<>();
        String previous = "";
        int previousEnd = 0;
        for (Span comment : source.comments()) {
            String text = source.text().substring(comment.start(), comment.end());
            boolean afterCondition = isStonecutter(previous)
                    && source.text().substring(previousEnd, comment.start()).isBlank();
            if (!text.startsWith("/**") && !isStonecutter(text) && !(text.startsWith("/*") && afterCondition)) {
                found.add(source.lineAt(comment.start()));
            }
            previous = text;
            previousEnd = comment.end();
        }
        return found;
    }

    private static boolean isStonecutter(String comment) {
        return STONECUTTER.stream().anyMatch(comment::startsWith);
    }

    /** Named classes, interfaces, enums and records with no javadoc; anonymous classes need none. */
    private static List<Integer> classesWithoutJavadoc(JavaSource source) {
        List<Integer> found = new ArrayList<>();
        new TreePathScanner<Void, Void>() {
            @Override
            public Void visitClass(ClassTree type, Void unused) {
                boolean anonymous = getCurrentPath().getParentPath().getLeaf() instanceof NewClassTree;
                if (!anonymous && source.docs().getDocCommentTree(getCurrentPath()) == null) {
                    found.add(source.lineOf(type));
                }
                return super.visitClass(type, unused);
            }
        }.scan(source.unit(), null);
        return found;
    }

    private static List<Integer> nestedTooDeep(JavaSource source) {
        List<Integer> found = new ArrayList<>();
        new NestingDepth(source, found).scan(source.unit(), 0);
        return found;
    }

    /** Lambdas with a block of more than one statement handed straight to a method or constructor. */
    private static List<Integer> longLambdasInCalls(JavaSource source) {
        List<Integer> found = new ArrayList<>();
        new TreePathScanner<Void, Void>() {
            @Override
            public Void visitLambdaExpression(LambdaExpressionTree lambda, Void unused) {
                Tree parent = getCurrentPath().getParentPath().getLeaf();
                boolean inCall = parent instanceof MethodInvocationTree || parent instanceof NewClassTree;
                boolean severalStatements = lambda.getBody() instanceof BlockTree
                        && ((BlockTree) lambda.getBody()).getStatements().size() > 1;
                if (inCall && severalStatements) {
                    found.add(source.lineOf(lambda));
                }
                return super.visitLambdaExpression(lambda, unused);
            }
        }.scan(source.unit(), null);
        return found;
    }

    private JavaSource planted(String... lines) {
        Path file = plantedFolder.resolve("Planted.java");
        try {
            Files.writeString(file, String.join("\n", lines) + "\n");
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return JavaSource.readAll(plantedFolder).get(0);
    }

    /**
     * Each loop and if nested deeper than allowed, counting from its method: an if's else-if goes on at the if's own
     * depth, a lambda's body carries on its method's.
     */
    private static final class NestingDepth extends TreePathScanner<Void, Integer> {
        private final JavaSource source;
        private final List<Integer> found;

        NestingDepth(JavaSource source, List<Integer> found) {
            this.source = source;
            this.found = found;
        }

        @Override
        public Void visitClass(ClassTree type, Integer depth) {
            return super.visitClass(type, 0);
        }

        @Override
        public Void visitMethod(MethodTree method, Integer depth) {
            return super.visitMethod(method, 0);
        }

        @Override
        public Void visitIf(IfTree branch, Integer depth) {
            enter(branch, depth);
            scan(branch.getCondition(), depth);
            scan(branch.getThenStatement(), depth + 1);
            boolean elseIf = branch.getElseStatement() instanceof IfTree;
            scan(branch.getElseStatement(), elseIf ? depth : depth + 1);
            return null;
        }

        @Override
        public Void visitForLoop(ForLoopTree loop, Integer depth) {
            enter(loop, depth);
            return super.visitForLoop(loop, depth + 1);
        }

        @Override
        public Void visitEnhancedForLoop(EnhancedForLoopTree loop, Integer depth) {
            enter(loop, depth);
            return super.visitEnhancedForLoop(loop, depth + 1);
        }

        @Override
        public Void visitWhileLoop(WhileLoopTree loop, Integer depth) {
            enter(loop, depth);
            return super.visitWhileLoop(loop, depth + 1);
        }

        @Override
        public Void visitDoWhileLoop(DoWhileLoopTree loop, Integer depth) {
            enter(loop, depth);
            return super.visitDoWhileLoop(loop, depth + 1);
        }

        private void enter(Tree statement, int depth) {
            if (depth >= DEEPEST_NESTING) {
                found.add(source.lineOf(statement));
            }
        }
    }

    /**
     * One Java source as the JDK's compiler parses it: its text, its tree and javadoc, and where its comments are and
     * what isn't code (comments, quoted text and text blocks).
     */
    private record JavaSource(Path path, String text, CompilationUnitTree unit, DocTrees docs, List<Span> comments,
            BitSet notCode) {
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

        int lineOf(Tree tree) {
            return (int) unit.getLineMap().getLineNumber(docs.getSourcePositions().getStartPosition(unit, tree));
        }

        int lineAt(int offset) {
            return (int) unit.getLineMap().getLineNumber(offset);
        }
    }

    /** Where something starts and ends in a source's text, as offsets. */
    private record Span(int start, int end) {
    }
}
