package dev.flatgen.states.rules;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.flatgen.packs.rules.PackFiles;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Ids;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The copy of a dimension's biome that fills its stated rows (F34), under Flatgen's id: the copied biome whose first
 * decoration step fills the rows before anything else, and which keeps the biome's own features only while the
 * preset's decorations are on.
 */
public final class BiomeCopy {
    private static final String FEATURES = "features";
    private static final int PARTS = 3;

    private BiomeCopy() {
    }

    /**
     * What a copy the game holds says of the preset: its stated rows, with every property of their states, and whether
     * the preset's decorations are on, as they are when the copy has any feature that is not a fill.
     *
     * @param fills       the stated rows
     * @param decorations whether the decorations are on
     */
    public record ReadBack(List<StateRows.Fill> fills, boolean decorations) {
        public ReadBack {
            fills = List.copyOf(fills);
        }
    }

    /** The id of a dimension's copy of a biome, the biome's own in it: {@code flatgen:overworld/minecraft/plains}. */
    public static String id(Dimension dimension, String biome) {
        return PackFiles.NAMESPACE + ":" + dimension.key() + "/" + Ids.namespace(biome) + "/" + Ids.path(biome);
    }

    /** The biome a copy is of; none for an id that is not a copy's. */
    public static Optional<String> copied(String id) {
        if (!id.startsWith(PackFiles.NAMESPACE + ":")) {
            return Optional.empty();
        }
        String[] parts = Ids.path(id).split("/", PARTS);
        return parts.length == PARTS ? Optional.of(parts[1] + ":" + parts[2]) : Optional.empty();
    }

    /**
     * The copy, from the copied biome as the game's codec writes it. Its first step lists the fills and the biome's own
     * features all inline, as the game takes a step of inline features or of ids, never both.
     *
     * @param biome       the copied biome
     * @param firstStep   the biome's own features of its first step, each inline
     * @param fills       the stated rows' fills, each the game's {@code fill_layer} feature inline
     * @param decorations whether the biome's own features stay
     */
    public static JsonObject of(JsonObject biome, JsonArray firstStep, JsonArray fills, boolean decorations) {
        JsonArray first = fills.deepCopy();
        if (decorations) {
            first.addAll(firstStep);
        }
        JsonArray own = biome.has(FEATURES) ? biome.getAsJsonArray(FEATURES) : new JsonArray();
        JsonArray steps = new JsonArray();
        steps.add(first);
        for (int step = 1; decorations && step < own.size(); step++) {
            steps.add(own.get(step));
        }
        JsonObject copy = biome.deepCopy();
        copy.add(FEATURES, steps);
        return copy;
    }

    /** Reads back a copy as the game's codec writes it, a step of one feature written as that feature alone. */
    public static ReadBack readBack(JsonObject copy) {
        JsonArray steps = copy.has(FEATURES) ? copy.getAsJsonArray(FEATURES) : new JsonArray();
        List<StateRows.Fill> fills = new ArrayList<>();
        boolean decorations = false;
        for (int step = 0; step < steps.size(); step++) {
            List<JsonElement> features = features(steps.get(step));
            features.stream().map(FillFeatures::read).flatMap(Optional::stream).forEach(fills::add);
            decorations |= features.stream().anyMatch(feature -> FillFeatures.read(feature).isEmpty());
        }
        return new ReadBack(fills, decorations);
    }

    /** A step's features: a list's elements, or the one feature or tag a step of one is written as. */
    private static List<JsonElement> features(JsonElement step) {
        List<JsonElement> features = new ArrayList<>();
        if (step.isJsonArray()) {
            step.getAsJsonArray().forEach(features::add);
        } else {
            features.add(step);
        }
        return features;
    }
}
