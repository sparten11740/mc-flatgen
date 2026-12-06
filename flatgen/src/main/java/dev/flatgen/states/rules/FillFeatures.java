package dev.flatgen.states.rules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.flatgen.json.rules.JsonFields;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * A stated row's fill read back from the game's {@code fill_layer} feature, inline in a copy biome as the game's codec
 * writes it: before 26.3 its height and state in a {@code config} and the state's {@code Name} and {@code Properties},
 * from 26.3 on beside its type and the state's {@code id} and {@code properties}.
 */
public final class FillFeatures {
    private static final String FILL_LAYER = "minecraft:fill_layer";

    private FillFeatures() {
    }

    /** The fill an inline placed feature is, with every property its block's state has; none for another feature. */
    public static Optional<StateRows.Fill> read(JsonElement placed) {
        Optional<JsonObject> feature = object(placed, "feature")
                .filter(found -> isText(found.get("type")) && found.get("type").getAsString().equals(FILL_LAYER));
        Optional<JsonObject> config = feature.map(found -> object(found, "config").orElse(found));
        Optional<JsonObject> state = config.flatMap(found -> object(found, "state"));
        Optional<JsonElement> block = state.map(found -> either(found, "Name", "id")).filter(FillFeatures::isText);
        if (config.isEmpty() || block.isEmpty() || config.get().get("height") == null
                || !JsonFields.isInteger(config.get().get("height"))) {
            return Optional.empty();
        }
        return Optional.of(new StateRows.Fill(config.get().get("height").getAsInt(), block.get().getAsString(),
                properties(state.get())));
    }

    private static boolean isText(JsonElement value) {
        return value != null && JsonFields.isText(value);
    }

    private static Optional<JsonObject> object(JsonElement parent, String key) {
        return Optional.of(parent).filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject)
                .map(found -> found.get(key)).filter(found -> found != null && found.isJsonObject())
                .map(JsonElement::getAsJsonObject);
    }

    /** A key's value, or else the other key's: one of the two names a version gives it; null when neither is there. */
    private static JsonElement either(JsonObject object, String key, String otherKey) {
        return object.has(key) ? object.get(key) : object.get(otherKey);
    }

    private static Map<String, String> properties(JsonObject state) {
        Map<String, String> properties = new TreeMap<>();
        String key = state.has("Properties") ? "Properties" : "properties";
        object(state, key).ifPresent(found -> found.entrySet().stream()
                .filter(property -> isText(property.getValue()))
                .forEach(property -> properties.put(property.getKey(), property.getValue().getAsString())));
        return properties;
    }
}
