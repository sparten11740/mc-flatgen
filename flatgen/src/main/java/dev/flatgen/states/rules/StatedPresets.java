package dev.flatgen.states.rules;

import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.Stack;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A preset as a world's superflat settings keep it once the world's data pack holds its stated layers (F34), and the
 * preset such settings stand for: each dimension with stated layers has their rows as stand-ins and its biome as
 * Flatgen's copy, and the overworld its features on, the copy keeping the biome's own only with the decorations.
 */
public final class StatedPresets {
    private StatedPresets() {
    }

    /** The preset with each layer's state as its block keeps it: values the block lacks or has by default left out. */
    public static Preset kept(Preset preset, Function<String, BlockProperties> properties) {
        Preset kept = preset;
        for (Dimension dimension : Dimension.values()) {
            kept = kept.withStack(dimension, preset.stack(dimension).map(stack -> new Stack(stack.layers().stream()
                    .map(layer -> new Layer(layer.block(), layer.height(),
                            properties.apply(layer.block()).kept(layer.state())))
                    .toList(), stack.biome())));
        }
        return kept;
    }

    /**
     * Skip leaves the Overworld to its pack. Keep the screen's previous layers as a fallback without needing
     * biome copies, and leave the global structures switch alone. Other dimensions and world options still apply.
     */
    public static Preset skipOverworld(Preset chosen, Preset previous) {
        List<Layer> fallback = previous.layers().stream()
                .map(layer -> new Layer(layer.block(), layer.height())).toList();
        return chosen.withLayers(fallback).withBiome(previous.biome()).withStructureSets(Optional.empty())
                .withDecorations(previous.decorations(), previous.lakes());
    }

    /**
     * The dimensions whose layers must win over a mod or data pack that makes the dimension itself: the Overworld when
     * the player chose so, the Nether and the End whenever the preset makes them flat.
     *
     * @param overworld whether the player's layers win in the Overworld
     * @param packMakes whether a pack makes a dimension, or would without Flatgen's override
     */
    public static Set<Dimension> overridden(Preset preset, boolean overworld, Predicate<Dimension> packMakes) {
        Set<Dimension> overridden = EnumSet.noneOf(Dimension.class);
        if (overworld) {
            overridden.add(Dimension.OVERWORLD);
        }
        Dimension.OTHERS.stream().filter(dimension -> preset.stack(dimension).isPresent()).filter(packMakes)
                .forEach(overridden::add);
        return overridden;
    }

    /** The preset as the world keeps it. */
    public static Preset forTheWorld(Preset preset) {
        Preset world = preset;
        for (Dimension dimension : Dimension.values()) {
            world = world.withStack(dimension, preset.stack(dimension).map(stack -> forTheWorld(dimension, stack)));
        }
        return preset.stack(Dimension.OVERWORLD).orElseThrow().hasStates() ? world.withDecorations(true, preset.lakes())
                : world;
    }

    /**
     * The preset as the world keeps it, each stack on the biome it copies, as the game can write it before the copies
     * are among its biomes.
     */
    public static Preset onOwnBiomes(Preset world) {
        Preset own = world;
        for (Dimension dimension : Dimension.values()) {
            own = own.withStack(dimension, world.stack(dimension).map(stack -> new Stack(stack.layers(),
                    BiomeCopy.copied(stack.biome()).orElse(stack.biome()))));
        }
        return own;
    }

    /**
     * The preset settings kept as {@link #forTheWorld} stand for, by what each dimension's copy reads back as: its
     * stated layers, the biome it copies, and for the overworld the decorations.
     */
    public static Preset restored(Preset world, Map<Dimension, BiomeCopy.ReadBack> readBacks) {
        Preset preset = world;
        for (Dimension dimension : Dimension.values()) {
            Optional<BiomeCopy.ReadBack> read = Optional.ofNullable(readBacks.get(dimension));
            preset = preset.withStack(dimension, world.stack(dimension).map(stack -> restored(stack, read)));
        }
        Preset withStacks = preset;
        return Optional.ofNullable(readBacks.get(Dimension.OVERWORLD))
                .map(read -> withStacks.withDecorations(read.decorations(), world.lakes())).orElse(withStacks);
    }

    private static Stack forTheWorld(Dimension dimension, Stack stack) {
        return stack.hasStates() ? new Stack(StateRows.standIns(stack.layers()), BiomeCopy.id(dimension, stack.biome()))
                : stack;
    }

    private static Stack restored(Stack stack, Optional<BiomeCopy.ReadBack> read) {
        return new Stack(read.map(found -> StateRows.restored(stack.layers(), found.fills())).orElse(stack.layers()),
                BiomeCopy.copied(stack.biome()).orElse(stack.biome()));
    }
}
