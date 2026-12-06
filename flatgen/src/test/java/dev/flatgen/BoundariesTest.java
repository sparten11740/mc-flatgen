package dev.flatgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The package rules of docs/plan.md 3.1 and 3.3, and decision 2.3 that no mixin changes the Create World screen, read
 * from the sources as checked in: each test is one rule and lists what breaks it, mostly references. A reference is an
 * import or a fully qualified name in the code outside comments and text.
 */
class BoundariesTest {
    /** The packages of each loader's API, by the platform half allowed to name them. */
    private static final Map<String, List<String>> LOADER_APIS = Map.of(
            "neoforge", List.of("net.neoforged."),
            "forge", List.of("net.minecraftforge."),
            "fabric", List.of("net.fabricmc."));
    /** What rules may use besides other rules: the JDK and Gson. */
    private static final List<String> RULES_LIBRARIES = List.of("java.", "com.google.gson.");
    private static final String ROOT = "dev.flatgen";
    private static final String PLATFORM = ROOT + ".platform";
    private static final String VERSION_ADAPTERS = ROOT + ".mc";
    private static final String GUI_TOOLKIT = ROOT + ".client.gui";
    private static final String COMPAT = ROOT + ".compat";
    private static final String LOADER_EVENTS = ROOT + ".client.LoaderEvents";
    /** The GameTests' shared code, which their own platform halves register. */
    private static final String GAME_TESTS = ROOT + ".gametest";
    /** The game's drawing and its own widgets, which only the toolkit and the version adapters use (plan 3.3). */
    private static final List<String> GAME_GUI = List.of(
            "net.minecraft.client.gui.GuiGraphics", "net.minecraft.client.gui.components.");
    /** The Create World screen, its tabs nested in it, which other mods hook into (plan 2.3). */
    private static final String CREATE_WORLD_SCREEN =
            "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen";
    /** The annotation that makes a class a mixin. */
    private static final String MIXIN = "org.spongepowered.asm.mixin.Mixin";

    private static final List<SourceFile> SOURCES = mainSources(JavaSource.SRC, JavaSource.PROJECT);

    @Test
    void readsTheSources() {
        assertTrue(SOURCES.stream().anyMatch(file -> file.packageName().equals(ROOT)), "found no sources in " + ROOT);
    }

    @Test
    void rulesUseOnlyTheJdkGsonAndOtherRules() {
        assertNone(SourceFile::isRules, (file, reference) -> !isRulesOrLibrary(reference));
    }

    @Test
    void onlyALoadersOwnPlatformHalfNamesItsApi() {
        assertNone(file -> true, (file, reference) -> isLoaderApi(reference) && !isAllowedApi(file, reference));
    }

    @Test
    void nothingOutsideAPlatformHalfDependsOnIt() {
        assertNone(file -> true, BoundariesTest::reachesAnotherPlatformHalf);
    }

    @Test
    void versionAdaptersDependOnlyOnRulesTheRootAndEachOther() {
        assertNone(file -> isUnder(file.packageName(), VERSION_ADAPTERS),
                (file, reference) -> isOwn(reference) && !isRulesOrRoot(reference)
                        && !isUnder(packageOf(reference), VERSION_ADAPTERS));
    }

    @Test
    void theGuiToolkitDependsOnlyOnItselfVersionAdaptersRulesAndTheRoot() {
        assertNone(file -> isUnder(file.packageName(), GUI_TOOLKIT),
                (file, reference) -> isOwn(reference) && !isRulesOrRoot(reference)
                        && !isUnder(packageOf(reference), GUI_TOOLKIT)
                        && !isUnder(packageOf(reference), VERSION_ADAPTERS));
    }

    @Test
    void onlyTheGuiToolkitAndVersionAdaptersDrawWithTheGame() {
        assertNone(file -> !isUnder(file.packageName(), GUI_TOOLKIT)
                        && !isUnder(file.packageName(), VERSION_ADAPTERS),
                (file, reference) -> startsWithAny(reference, GAME_GUI));
    }

    @Test
    void theRootDependsOnNothingOfFlatgen() {
        assertNone(file -> file.packageName().equals(ROOT),
                (file, reference) -> isOwn(reference) && !packageOf(reference).equals(ROOT));
    }

    @Test
    void onlyPlatformHalvesDependOnIntegrations() {
        assertNone(file -> file.platformHalf().isEmpty() && !isUnder(file.packageName(), COMPAT),
                (file, reference) -> isUnder(packageOf(reference), COMPAT));
    }

    @Test
    void platformHalvesForwardToLoaderEventsAndNameNoFeature() {
        assertNone(file -> file.platformHalf().isPresent(), (file, reference) -> isOwn(reference)
                && !reference.equals(LOADER_EVENTS) && !packageOf(reference).equals(ROOT)
                && List.of(PLATFORM, COMPAT, VERSION_ADAPTERS, GAME_TESTS).stream()
                        .noneMatch(allowed -> isUnder(packageOf(reference), allowed)));
    }

    @Test
    void onlyPlatformHalvesDependOnLoaderEvents() {
        assertNone(file -> file.platformHalf().isEmpty(), (file, reference) -> reference.equals(LOADER_EVENTS));
    }

    @Test
    void onlyClientCodeIntegrationsAndPlatformHalvesDependOnClientCode() {
        assertNone(file -> !file.isClient() && file.platformHalf().isEmpty() && !isUnder(file.packageName(), COMPAT),
                (file, reference) -> isOwn(reference) && hasSegment(packageOf(reference), "client"));
    }

    @Test
    void noMixinChangesTheCreateWorldScreen() {
        List<String> found = mixinsIntoTheCreateWorldScreen(SOURCES);
        assertEquals(List.of(), found, String.join("\n", found));
    }

    @Test
    void findsAMixinIntoTheCreateWorldScreen(@TempDir Path src) throws IOException {
        Path mixin = src.resolve("main/java/dev/flatgen/editor/client/mixins/WorldTabMixin.java");
        Files.createDirectories(mixin.getParent());
        Files.writeString(mixin, String.join("\n",
                "package dev.flatgen.editor.client.mixins;",
                "import " + MIXIN + ";",
                "@Mixin(targets = \"" + CREATE_WORLD_SCREEN.replace('.', '/') + "$WorldTab\")",
                "abstract class WorldTabMixin {",
                "}"));
        List<String> found = mixinsIntoTheCreateWorldScreen(mainSources(src, JavaSource.readAll(src)));
        assertEquals(List.of(mixin.toString()), found);
    }

    /** The sources of the mod's own trees under src, leaving out the tests. */
    private static List<SourceFile> mainSources(Path src, List<JavaSource> sources) {
        return sources.stream()
                .filter(source -> !src.relativize(source.path()).startsWith("test"))
                .map(SourceFile::of)
                .collect(Collectors.toList());
    }

    /** Fails listing every reference of the chosen files that breaks the rule. */
    private static void assertNone(Predicate<SourceFile> files, BiPredicate<SourceFile, String> breaksRule) {
        List<String> found = SOURCES.stream()
                .filter(files)
                .flatMap(file -> file.referencesMatching(breaksRule))
                .sorted()
                .collect(Collectors.toList());
        assertEquals(List.of(), found, String.join("\n", found));
    }

    /**
     * The mixins naming the Create World screen or a tab nested in it anywhere, a target's text too, as private tabs
     * are named, in Java's spelling or the JVM's.
     */
    private static List<String> mixinsIntoTheCreateWorldScreen(List<SourceFile> sources) {
        return sources.stream()
                .filter(file -> file.references().contains(MIXIN))
                .filter(file -> file.text().replace('/', '.').contains(CREATE_WORLD_SCREEN))
                .map(file -> file.path().toString())
                .collect(Collectors.toList());
    }

    private static boolean isRulesOrLibrary(String reference) {
        boolean isRules = isOwn(reference) && hasSegment(packageOf(reference), "rules");
        return isRules || startsWithAny(reference, RULES_LIBRARIES);
    }

    private static boolean isRulesOrRoot(String reference) {
        return hasSegment(packageOf(reference), "rules") || packageOf(reference).equals(ROOT);
    }

    private static boolean isAllowedApi(SourceFile file, String reference) {
        return startsWithAny(reference, file.platformHalf().map(LOADER_APIS::get).orElse(List.of()));
    }

    private static boolean reachesAnotherPlatformHalf(SourceFile file, String reference) {
        Optional<String> half = platformHalfOf(packageOf(reference));
        return half.isPresent() && !half.equals(file.platformHalf());
    }

    private static boolean isOwn(String reference) {
        return isUnder(packageOf(reference), ROOT);
    }

    private static boolean isLoaderApi(String reference) {
        return LOADER_APIS.values().stream().anyMatch(apis -> startsWithAny(reference, apis));
    }

    private static boolean startsWithAny(String reference, List<String> prefixes) {
        return prefixes.stream().anyMatch(reference::startsWith);
    }

    private static boolean hasSegment(String name, String segment) {
        return Arrays.asList(name.split("\\.")).contains(segment);
    }

    private static boolean isUnder(String packageName, String parent) {
        return packageName.equals(parent) || packageName.startsWith(parent + ".");
    }

    /**
     * The package a reference is in: its leading segments up to the first class name, which Java's naming starts with a
     * capital, so nested classes, static members and wildcards all resolve to their package.
     */
    private static String packageOf(String reference) {
        List<String> segments = new ArrayList<>();
        for (String segment : reference.split("\\.")) {
            if (Character.isUpperCase(segment.charAt(0))) {
                break;
            }
            segments.add(segment);
        }
        return String.join(".", segments);
    }

    /** The loader half of dev.flatgen.platform a package is in, if it is in one. */
    private static Optional<String> platformHalfOf(String packageName) {
        if (!packageName.startsWith(PLATFORM + ".")) {
            return Optional.empty();
        }
        String half = packageName.substring(PLATFORM.length() + 1).split("\\.")[0];
        return LOADER_APIS.containsKey(half) ? Optional.of(half) : Optional.empty();
    }

    /** One Java source of the mod: where it is, its package, every name it references, and its text. */
    private record SourceFile(Path path, String packageName, Set<String> references, String text) {
        private static final Pattern PACKAGE = Pattern.compile("^package\\s+([\\w.]+);", Pattern.MULTILINE);
        private static final Pattern IMPORT =
                Pattern.compile("^import\\s+(?:static\\s+)?([\\w.]+?)(?:\\.\\*)?;", Pattern.MULTILINE);
        /** A fully qualified class name in code: lower-case package segments, then a capitalised class. */
        private static final Pattern QUALIFIED_NAME = Pattern.compile("\\b(?:[a-z][a-z0-9_]*\\.)+[A-Z]\\w*");
        /** The package and import lines, which name nothing the code uses. */
        private static final Pattern DECLARATIONS = Pattern.compile("^(?:package|import)\\s[^;]*;", Pattern.MULTILINE);

        /** A source's package and references, read from its code without comments and quoted text. */
        static SourceFile of(JavaSource source) {
            String code = source.code();
            Matcher packageMatch = PACKAGE.matcher(code);
            String packageName = packageMatch.find() ? packageMatch.group(1) : "";
            Set<String> references = new LinkedHashSet<>(matches(IMPORT, code));
            references.addAll(matches(QUALIFIED_NAME, DECLARATIONS.matcher(code).replaceAll(" ")));
            return new SourceFile(source.path(), packageName, references, source.text());
        }

        private static List<String> matches(Pattern pattern, String text) {
            Matcher matcher = pattern.matcher(text);
            List<String> found = new ArrayList<>();
            while (matcher.find()) {
                found.add(matcher.groupCount() > 0 ? matcher.group(1) : matcher.group());
            }
            return found;
        }

        boolean isRules() {
            return hasSegment(packageName, "rules");
        }

        boolean isClient() {
            return hasSegment(packageName, "client");
        }

        Optional<String> platformHalf() {
            return platformHalfOf(packageName);
        }

        /** Each reference that breaks the rule, as a line naming this file and the reference. */
        Stream<String> referencesMatching(BiPredicate<SourceFile, String> breaksRule) {
            return references.stream()
                    .filter(reference -> breaksRule.test(this, reference))
                    .map(reference -> path + " references " + reference);
        }
    }
}
