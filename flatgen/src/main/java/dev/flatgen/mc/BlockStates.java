package dev.flatgen.mc;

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
    private BlockStates() {
    }

    /** The block's properties as it is by default; none for a block the game lacks. */
    public static Map<String, String> defaults(String block) {
        Map<String, String> defaults = new TreeMap<>();
        block(block).map(Block::defaultBlockState)
                .ifPresent(state -> state.getProperties().forEach(property -> defaults.put(property.getName(),
                        value(state, property))));
        return defaults;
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
