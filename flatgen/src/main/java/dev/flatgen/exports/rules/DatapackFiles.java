package dev.flatgen.exports.rules;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.flatgen.json.rules.JsonFields;
import dev.flatgen.packs.rules.PackFiles;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * The files of a datapack that adds a preset as a World Type (F21), by their paths in the pack: its {@code
 * pack.mcmeta}, the world preset, the {@code #minecraft:normal} tag entry that lists it on the Create World screen,
 * the World Type's name, read when the pack is also used as a resource pack, and any further files the preset needs.
 */
public final class DatapackFiles {
    private DatapackFiles() {
    }

    /**
     * A pack's files.
     *
     * @param formats the resource and data pack formats of the game's version, the pack saying it takes both
     * @param id      the world preset's path, letters, digits and underscores
     * @param name    the World Type's name, the preset's
     * @param preset  the world preset, as the game writes one
     * @param extras  further files by path, as the biome copies of stated layers (F34)
     */
    public record Pack(PackFiles.Formats formats, String id, String name, String preset, Map<String, String> extras) {
    }

    /** The pack's files, by path, in the order a zip lists them. */
    public static Map<String, String> of(Pack pack) {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("pack.mcmeta", PackFiles.mcmeta(pack.formats(), pack.name()));
        files.put(PackFiles.path("worldgen/world_preset", PackFiles.NAMESPACE + ":" + pack.id()), pack.preset());
        files.put(PackFiles.path("tags/worldgen/world_preset", "minecraft:normal"),
                JsonFields.PRETTY.toJson(tag(pack.id())));
        JsonObject words = new JsonObject();
        words.addProperty("generator." + PackFiles.NAMESPACE + "." + pack.id(), pack.name());
        files.put("assets/" + PackFiles.NAMESPACE + "/lang/en_us.json", JsonFields.PRETTY.toJson(words));
        files.putAll(new TreeMap<>(pack.extras()));
        return files;
    }

    private static JsonObject tag(String id) {
        JsonArray values = new JsonArray();
        values.add(PackFiles.NAMESPACE + ":" + id);
        JsonObject tag = new JsonObject();
        tag.add("values", values);
        return tag;
    }
}
