package dev.flatgen.preset.rules;

import java.util.List;
import java.util.Map;

/**
 * The ids of a preset that the game does not have, by what they name, typically from a mod that is not installed.
 *
 * @param blocks        layers' blocks
 * @param properties    layers' properties or values their blocks lack, each as {@link #property} writes it
 * @param biomes        the biome
 * @param structureSets structure sets or tags of them
 */
public record MissingIds(List<String> blocks, List<String> properties, List<String> biomes,
        List<String> structureSets) {
    /** Nothing missing: the game has every id. */
    public static final MissingIds NONE = new MissingIds(List.of(), List.of(), List.of(), List.of());

    public MissingIds {
        blocks = List.copyOf(blocks);
        properties = List.copyOf(properties);
        biomes = List.copyOf(biomes);
        structureSets = List.copyOf(structureSets);
    }

    /** Whether the game has everything the preset names. */
    public boolean isEmpty() {
        return blocks.isEmpty() && properties.isEmpty() && biomes.isEmpty() && structureSets.isEmpty();
    }

    /** A block's property set so, as a missing one is listed: {@code block[name=value]}. */
    public static String property(String block, String name, String value) {
        return block + "[" + StateText.write(Map.of(name, value)) + "]";
    }
}
