package dev.flatgen.preset.rules;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.flatgen.json.rules.JsonFields;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Layers as JSON, bottom first, each {@code {"block": id, "height": blocks, "properties": {name: value}}}, the block
 * state's properties left out when the player set none: so a plain layer is written as the game's own superflat
 * settings write it.
 */
final class LayerJson {
    private static final String BLOCK = "block";
    private static final String HEIGHT = "height";
    private static final String PROPERTIES = "properties";

    private LayerJson() {
    }

    /** The layers of a list; a layer that cannot be read is left out and noted. */
    static List<Layer> read(JsonArray array, List<String> problems) {
        List<Layer> layers = new ArrayList<>();
        for (int index = 0; index < array.size(); index++) {
            JsonElement element = array.get(index);
            String where = "layer " + (index + 1);
            if (!element.isJsonObject() || !hasBlockAndHeight(element.getAsJsonObject())) {
                problems.add(where + " needs a block id and a height of at least 1, so it was left out");
                continue;
            }
            JsonObject layer = element.getAsJsonObject();
            layers.add(new Layer(layer.get(BLOCK).getAsString(), layer.get(HEIGHT).getAsInt(),
                    state(layer, where, problems)));
        }
        return layers;
    }

    /** A layer's state; properties that are not an object, or a property whose value is not text, are noted. */
    private static Map<String, String> state(JsonObject layer, String where, List<String> problems) {
        Map<String, String> state = new TreeMap<>();
        JsonElement properties = layer.get(PROPERTIES);
        if (properties == null || properties.isJsonNull()) {
            return state;
        }
        if (!properties.isJsonObject()) {
            problems.add(where + "'s properties should be an object of names and values, so they were left out");
            return state;
        }
        properties.getAsJsonObject().entrySet().forEach(property -> addProperty(state, property, where, problems));
        return state;
    }

    private static void addProperty(Map<String, String> state, Map.Entry<String, JsonElement> property, String where,
            List<String> problems) {
        if (JsonFields.isText(property.getValue())) {
            state.put(property.getKey(), property.getValue().getAsString());
        } else {
            problems.add(where + "'s " + property.getKey() + " should be text, so it was left out");
        }
    }

    /** The layers as a list. */
    static JsonArray write(List<Layer> layers) {
        JsonArray array = new JsonArray();
        for (Layer layer : layers) {
            JsonObject entry = new JsonObject();
            entry.addProperty(BLOCK, layer.block());
            entry.addProperty(HEIGHT, layer.height());
            if (layer.hasState()) {
                JsonObject properties = new JsonObject();
                layer.state().forEach(properties::addProperty);
                entry.add(PROPERTIES, properties);
            }
            array.add(entry);
        }
        return array;
    }

    private static boolean hasBlockAndHeight(JsonObject layer) {
        JsonElement block = layer.get(BLOCK);
        JsonElement height = layer.get(HEIGHT);
        return block != null && JsonFields.isText(block) && height != null && JsonFields.isInteger(height)
                && height.getAsInt() >= 1;
    }
}
