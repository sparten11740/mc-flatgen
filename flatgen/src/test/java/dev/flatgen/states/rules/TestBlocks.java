package dev.flatgen.states.rules;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Blocks' properties as the game defines them, for tests. */
public final class TestBlocks {
    /** Oak stairs: four facings, two halves, five shapes and water. */
    public static final BlockProperties STAIRS = properties(Map.of("facing", "north", "half", "bottom",
            "shape", "straight", "waterlogged", "false"), "facing=north,south,west,east", "half=top,bottom",
            "shape=straight,inner_left,inner_right,outer_left,outer_right", "waterlogged=true,false");
    /** An oak slab: three halves and water. */
    public static final BlockProperties SLAB = properties(Map.of("type", "bottom", "waterlogged", "false"),
            "type=top,bottom,double", "waterlogged=true,false");
    /** Tall grass, in a lower and an upper half. */
    public static final BlockProperties TALL_GRASS = properties(Map.of("half", "lower"), "half=upper,lower");
    /** A chest: its facing, its kind and water. */
    public static final BlockProperties CHEST = properties(Map.of("facing", "north", "type", "single",
            "waterlogged", "false"), "facing=north,south,west,east", "type=single,left,right",
            "waterlogged=true,false");

    private TestBlocks() {
    }

    /** Properties of these defaults and values, each written {@code name=value,value}, in their order. */
    private static BlockProperties properties(Map<String, String> defaults, String... properties) {
        Map<String, List<String>> values = new LinkedHashMap<>();
        for (String property : properties) {
            String[] nameAndValues = property.split("=", 2);
            values.put(nameAndValues[0], Arrays.asList(nameAndValues[1].split(",")));
        }
        return new BlockProperties(values, defaults);
    }
}
