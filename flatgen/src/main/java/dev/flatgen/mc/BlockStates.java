package dev.flatgen.mc;

import dev.flatgen.states.rules.BlockProperties;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** A block's properties as the game defines them (F34), by name and value as the game writes them. */
public final class BlockStates {
    /** The properties of the blocks asked for, kept: a block's are the same for as long as the game runs. */
    private static final Map<String, BlockProperties> PROPERTIES = new HashMap<>();

    private BlockStates() {
    }

    /** The block's properties as it is by default; none for a block the game lacks. */
    public static Map<String, String> defaults(String block) {
        return block(block).map(BlockStates::defaultsOf).orElseGet(TreeMap::new);
    }

    /** The block's properties with their values, in the game's order, and as it comes; none for a block it lacks. */
    public static BlockProperties properties(String block) {
        return PROPERTIES.computeIfAbsent(block,
                id -> block(id).map(BlockStates::propertiesOf).orElse(BlockProperties.NONE));
    }

    /**
     * The block in a state of these properties, each one it lacks or a value it does not take left at its default; air
     * for a block the game lacks, which Done never hands over, as it replaces missing blocks first.
     */
    public static BlockState state(String block, Map<String, String> properties) {
        BlockState state = block(block).orElse(Blocks.AIR).defaultBlockState();
        for (Map.Entry<String, String> property : properties.entrySet()) {
            state = with(state, state.getBlock().getStateDefinition().getProperty(property.getKey()),
                    property.getValue());
        }
        return state;
    }

    private static BlockProperties propertiesOf(Block block) {
        Map<String, List<String>> values = new LinkedHashMap<>();
        for (Property<?> property : block.getStateDefinition().getProperties()) {
            values.put(property.getName(), names(property));
        }
        return new BlockProperties(values, defaultsOf(block));
    }

    private static Map<String, String> defaultsOf(Block block) {
        return values(block.defaultBlockState());
    }

    /** A block state's properties, by name and value as the game writes them. */
    static Map<String, String> values(BlockState state) {
        Map<String, String> values = new TreeMap<>();
        state.getProperties().forEach(property -> values.put(property.getName(), value(state, property)));
        return values;
    }

    private static <T extends Comparable<T>> List<String> names(Property<T> property) {
        return property.getPossibleValues().stream().map(property::getName).toList();
    }

    private static Optional<Block> block(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? Optional.empty() : BuiltInRegistries.BLOCK.getOptional(location);
    }

    private static <T extends Comparable<T>> String value(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
        return property == null ? state : property.getValue(value).map(found -> state.setValue(property, found))
                .orElse(state);
    }
}
