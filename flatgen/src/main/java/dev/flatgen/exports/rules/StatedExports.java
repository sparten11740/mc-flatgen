package dev.flatgen.exports.rules;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.flatgen.json.rules.JsonFields;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.Stack;
import dev.flatgen.states.rules.BiomeCopy;
import java.util.EnumMap;
import java.util.Map;

/**
 * A datapack export of a preset with stated layers (F34): its world preset written on the biomes it copies, which the
 * game's codec can name, then pointed at the copies the pack carries, each copy's dimension with features on, which
 * the copy keeps to the fills of its stated rows.
 */
public final class StatedExports {
    private StatedExports() {
    }

    /** Each dimension's copy of its biome, where the world, as {@code StatedPresets.forTheWorld} gives it, has one. */
    public static Map<Dimension, String> copies(Preset world) {
        Map<Dimension, String> copies = new EnumMap<>(Dimension.class);
        for (Dimension dimension : Dimension.values()) {
            world.stack(dimension).map(Stack::biome).filter(biome -> BiomeCopy.copied(biome).isPresent())
                    .ifPresent(copy -> copies.put(dimension, copy));
        }
        return copies;
    }

    /**
     * The world preset with each of these dimensions' superflat settings on its copy of the biome.
     *
     * @param worldPreset the world preset, as the game writes one
     * @param copies      the copy's id, by the id of the dimension's stem, as {@code minecraft:the_nether}
     */
    public static String onCopies(String worldPreset, Map<String, String> copies) {
        JsonObject preset = JsonParser.parseString(worldPreset).getAsJsonObject();
        JsonObject dimensions = preset.getAsJsonObject("dimensions");
        for (Map.Entry<String, String> copy : copies.entrySet()) {
            JsonObject settings = dimensions.getAsJsonObject(copy.getKey()).getAsJsonObject("generator")
                    .getAsJsonObject("settings");
            settings.addProperty("biome", copy.getValue());
            settings.addProperty("features", true);
        }
        return JsonFields.PRETTY.toJson(preset);
    }
}
