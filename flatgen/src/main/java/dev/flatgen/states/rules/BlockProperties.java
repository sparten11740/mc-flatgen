package dev.flatgen.states.rules;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A block's properties as the game defines them (F34): each one's values, in the game's order, and the block's state as
 * it comes; none for a block the game lacks.
 *
 * @param values   each property's values, by name, in the block's order
 * @param defaults each property's value as the block comes
 */
public record BlockProperties(Map<String, List<String>> values, Map<String, String> defaults) {
    /** The properties of a block without any, or one the game lacks. */
    public static final BlockProperties NONE = new BlockProperties(Map.of(), Map.of());

    public BlockProperties {
        Map<String, List<String>> copied = new LinkedHashMap<>();
        values.forEach((name, allowed) -> copied.put(name, List.copyOf(allowed)));
        values = Collections.unmodifiableMap(copied);
        defaults = Map.copyOf(defaults);
    }

    /** Whether the block takes this value for this property. */
    public boolean allows(String property, String value) {
        return values.getOrDefault(property, List.of()).contains(value);
    }

    /**
     * The state as a layer keeps it: each property the block takes with that value, and none at its value as the block
     * comes, so a layer sitting as its block comes has no state.
     */
    public Map<String, String> kept(Map<String, String> state) {
        Map<String, String> kept = new TreeMap<>();
        for (Map.Entry<String, String> property : state.entrySet()) {
            if (allows(property.getKey(), property.getValue())
                    && !property.getValue().equals(defaults.get(property.getKey()))) {
                kept.put(property.getKey(), property.getValue());
            }
        }
        return kept;
    }

    /** The state as a layer keeps it with one property set to this value. */
    public Map<String, String> with(Map<String, String> state, String property, String value) {
        Map<String, String> next = new TreeMap<>(state);
        next.put(property, value);
        return kept(next);
    }

    /** The whole state: each property at the state's value where the block takes it, else as the block comes. */
    public Map<String, String> whole(Map<String, String> state) {
        Map<String, String> whole = new TreeMap<>(defaults);
        whole.putAll(kept(state));
        return whole;
    }
}
