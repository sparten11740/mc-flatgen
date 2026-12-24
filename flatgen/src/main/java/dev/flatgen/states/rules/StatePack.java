package dev.flatgen.states.rules;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.flatgen.json.rules.JsonFields;
import dev.flatgen.packs.rules.PackFiles;
import dev.flatgen.preset.rules.Dimension;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The data pack a world keeps its stated layers in (F34): its {@code pack.mcmeta} and each dimension's copy of its
 * biome, with the copy's place in every tag the biome is in. It also hides the files by which packs below it make the
 * dimensions the player made flat (F22). Its folder is named for those dimensions and a hash of the files, so changed
 * files are a pack the game takes as new and reloads.
 */
public final class StatePack {
    /** How the game lists the pack. */
    public static final String DESCRIPTION = "Flatgen block layers";
    /** What the folder of such a pack is named from, so that an earlier one can be told and left out. */
    private static final String FOLDER_PREFIX = "flatgen-";
    /** What the folder's name has for each dimension whose own data file the pack hides from the packs below it. */
    private static final Map<Dimension, String> OVERRIDE_MARKS = new EnumMap<>(Map.of(Dimension.OVERWORLD, "superflat",
            Dimension.NETHER, "nether", Dimension.END, "end"));
    private static final String MCMETA = "pack.mcmeta";
    /** How the game names a pack in a folder of packs: by the folder, under this. */
    private static final String FOLDER_SOURCE = "file/";
    private static final int HASH_LENGTH = 12;

    private static final Pattern NAME = Pattern.compile(FOLDER_PREFIX
            + OVERRIDE_MARKS.values().stream().map(mark -> "(?:" + mark + "-)?").collect(Collectors.joining())
            + "[0-9a-f]{" + HASH_LENGTH + "}");

    private StatePack() {
    }

    /**
     * A dimension's part of the pack.
     *
     * @param dimension   the dimension
     * @param biome       the id of its biome, the one copied
     * @param encoded     the biome as the game's codec writes it
     * @param firstStep   the biome's own features of its first decoration step, each inline
     * @param tags        the ids of the tags the biome is in
     * @param fills       its stated rows' fills, each the game's {@code fill_layer} feature inline
     * @param decorations whether the biome's own features stay
     */
    public record Part(Dimension dimension, String biome, JsonObject encoded, JsonArray firstStep, List<String> tags,
            JsonArray fills, boolean decorations) {
        public Part {
            tags = List.copyOf(tags);
        }
    }

    /**
     * The pack's folder.
     *
     * @param name  the folder's name
     * @param files the files' text, by path in the folder
     */
    public record Folder(String name, Map<String, String> files) {
        public Folder {
            files = Map.copyOf(files);
        }

        /** The id the game gives the pack among a world's data packs. */
        public String id() {
            return FOLDER_SOURCE + name;
        }

        /** Its data files by path, without its {@code pack.mcmeta}, as another pack carries them along. */
        public Map<String, String> dataFiles() {
            Map<String, String> data = new TreeMap<>(files);
            data.remove(MCMETA);
            return data;
        }
    }

    /** Only generated folders belong to us. Players can name their own packs with the same prefix. */
    public static boolean isFolder(String name) {
        return NAME.matcher(name).matches();
    }

    /** Whether a data pack's id is that of a generated world pack. */
    public static boolean isPackId(String id) {
        return id.startsWith(FOLDER_SOURCE) && isFolder(id.substring(FOLDER_SOURCE.length()));
    }

    /** The pack of these parts for a game of these pack formats. */
    public static Folder of(PackFiles.Formats formats, List<Part> parts) {
        return of(formats, parts, Set.of());
    }

    /** Recognise an existing choice even after Minecraft reloads the packs and rebuilds the generator. */
    public static boolean overrides(String id, Dimension dimension) {
        return isPackId(id) && List.of(id.split("-")).contains(OVERRIDE_MARKS.get(dimension));
    }

    /** One pack for the whole world, even when hiding other packs' dimensions is all it needs. */
    public static Folder of(PackFiles.Formats formats, List<Part> parts, Set<Dimension> overridden) {
        List<Dimension> hidden = Arrays.stream(Dimension.values()).filter(overridden::contains).toList();
        Map<String, String> files = new TreeMap<>();
        files.put(MCMETA, PackFiles.dataMcmeta(formats, DESCRIPTION, hidden.stream().map(StatePack::hiding).toList()));
        Map<String, JsonArray> tags = new TreeMap<>();
        parts.forEach(part -> addPart(files, tags, part));
        tags.forEach((tag, values) -> files.put(PackFiles.path("tags/worldgen/biome", tag),
                JsonFields.PRETTY.toJson(tag(values))));
        return new Folder(FOLDER_PREFIX + hidden.stream().map(dimension -> OVERRIDE_MARKS.get(dimension) + "-")
                .collect(Collectors.joining()) + hash(files), files);
    }

    /** Hides the data file by which a pack makes this dimension. */
    private static PackFiles.Filter hiding(Dimension dimension) {
        String file = switch (dimension) {
            case OVERWORLD -> "overworld";
            case NETHER -> "the_nether";
            case END -> "the_end";
        };
        return new PackFiles.Filter("^minecraft$", "^dimension/" + file + "\\.json$");
    }

    private static void addPart(Map<String, String> files, Map<String, JsonArray> tags, Part part) {
        String copy = BiomeCopy.id(part.dimension(), part.biome());
        files.put(PackFiles.path("worldgen/biome", copy), JsonFields.PRETTY.toJson(
                BiomeCopy.of(part.encoded(), part.firstStep(), part.fills(), part.decorations())));
        part.tags().forEach(tag -> tags.computeIfAbsent(tag, unused -> new JsonArray()).add(copy));
    }

    private static JsonObject tag(JsonArray values) {
        JsonObject tag = new JsonObject();
        tag.addProperty("replace", false);
        tag.add("values", values);
        return tag;
    }

    private static String hash(Map<String, String> files) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            files.forEach((path, text) -> digest.update((path + "\n" + text + "\n").getBytes(StandardCharsets.UTF_8)));
            return HexFormat.of().formatHex(digest.digest()).substring(0, HASH_LENGTH);
        } catch (NoSuchAlgorithmException noSha) {
            throw new IllegalStateException("this Java has no SHA-256", noSha);
        }
    }
}
