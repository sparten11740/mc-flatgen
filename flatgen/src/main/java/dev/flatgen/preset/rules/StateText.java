package dev.flatgen.preset.rules;

import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** A block state as text, {@code facing=east,half=top}, as the game's commands write one between brackets. */
public final class StateText {
    /** What a property's name or value may be made of, as the game's. */
    private static final String WORD = "[a-z0-9_]+";

    private StateText() {
    }

    /** The state's properties as {@code name=value}, by name, parted by commas. */
    public static String write(Map<String, String> state) {
        return new TreeMap<>(state).entrySet().stream().map(property -> property.getKey() + "=" + property.getValue())
                .collect(Collectors.joining(","));
    }

    /** The state a text writes; none when it is not {@code name=value} parted by commas, or names a property twice. */
    public static Optional<Map<String, String>> read(String text) {
        Map<String, String> state = new TreeMap<>();
        if (text.isBlank()) {
            return Optional.of(state);
        }
        for (String pair : text.split(",", -1)) {
            String[] parts = pair.split("=", -1);
            if (parts.length != 2 || !parts[0].strip().matches(WORD) || !parts[1].strip().matches(WORD)
                    || state.put(parts[0].strip(), parts[1].strip()) != null) {
                return Optional.empty();
            }
        }
        return Optional.of(state);
    }
}
