package dev.flatgen.mc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.preset.rules.Stack;
import dev.flatgen.states.rules.BiomeCopy;
import dev.flatgen.states.rules.StatePack;
import dev.flatgen.states.rules.StateRows;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
//? if >=26.3 {
/*import net.minecraft.world.level.levelgen.feature.FillLayerFeature;
*///?} else {
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.LayerConfiguration;
//?}
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * A dimension's biome as the data pack of its stated layers needs it (F34), and the stated layers read back from a
 * copy the world being created holds: through the game's own codecs, so the JSON is this version's.
 */
public final class StateBiomes {
    private StateBiomes() {
    }

    /**
     * The data pack's part of each dimension of the preset with stated layers, the overworld's keeping decorations as
     * the preset does.
     *
     * @throws IllegalStateException when the registries lack a stated stack's biome
     */
    public static List<StatePack.Part> parts(Preset preset, HolderLookup.Provider registries) {
        return Arrays.stream(Dimension.values())
                .flatMap(dimension -> preset.stack(dimension).filter(Stack::hasStates)
                        .map(stack -> part(registries, dimension, stack.biome(), StateRows.fills(stack.layers()),
                                dimension == Dimension.OVERWORLD && preset.decorations())).stream())
                .toList();
    }

    /**
     * A dimension's part of the pack: its biome as the game writes it, the biome's own first-step features each inline,
     * and the tags the biome is in.
     *
     * @throws IllegalStateException when the registries lack the biome
     */
    public static StatePack.Part part(HolderLookup.Provider registries, Dimension dimension, String biome,
            List<StateRows.Fill> fills, boolean decorations) {
        Holder.Reference<Biome> holder = biome(registries, biome)
                .orElseThrow(() -> new IllegalStateException("the game has no biome " + biome));
        RegistryOps<JsonElement> ops = FlatSettings.ops(registries);
        JsonObject encoded = encoded(holder.value(), ops);
        JsonArray filled = new JsonArray();
        fills.forEach(fill -> filled.add(fillFeature(fill, ops)));
        List<String> tags = holder.tags().map(TagKey::location).map(Object::toString).toList();
        return new StatePack.Part(dimension, biome, encoded, firstStep(encoded, ops), tags, filled, decorations);
    }

    /**
     * The encoded biome's own first-step features, each inline: read from what the codec wrote, ids and tags as the
     * features they name, so they match the other steps, which loaders' biome modifiers may have changed since.
     */
    private static JsonArray firstStep(JsonObject encoded, RegistryOps<JsonElement> ops) {
        JsonArray features = encoded.has("features") ? encoded.getAsJsonArray("features") : new JsonArray();
        JsonArray firstStep = new JsonArray();
        if (!features.isEmpty()) {
            FlatSettings.orThrow(PlacedFeature.LIST_CODEC.parse(ops, features.get(0))).stream()
                    .forEach(feature -> firstStep.add(FlatSettings.orThrow(
                            PlacedFeature.DIRECT_CODEC.encodeStart(ops, feature.value()))));
        }
        return firstStep;
    }

    /** A row's fill as the game's {@code fill_layer} feature, placed once a chunk, as this version writes it. */
    private static JsonElement fillFeature(StateRows.Fill fill, RegistryOps<JsonElement> ops) {
        BlockState state = BlockStates.state(fill.block(), fill.state());
        //? if >=26.3 {
        /*PlacedFeature placed = new PlacedFeature(Holder.direct(new FillLayerFeature(fill.row(), state)), List.of());
        *///?} else {
        PlacedFeature placed = new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.FILL_LAYER,
                new LayerConfiguration(fill.row(), state))), List.of());
        //?}
        return FlatSettings.orThrow(PlacedFeature.DIRECT_CODEC.encodeStart(ops, placed));
    }

    /**
     * What a dimension's copy says of the preset, each stated row with only the properties that differ from its
     * block's defaults; none when the id is no copy's or the registries lack it.
     */
    public static Optional<BiomeCopy.ReadBack> readBack(HolderLookup.Provider registries, String copy) {
        if (BiomeCopy.copied(copy).isEmpty()) {
            return Optional.empty();
        }
        return biome(registries, copy).map(holder -> readBack(holder.value(), registries));
    }

    /** What a copy says of the preset, each stated row with only the properties that differ from its defaults. */
    public static BiomeCopy.ReadBack readBack(Biome copy, HolderLookup.Provider registries) {
        BiomeCopy.ReadBack read = BiomeCopy.readBack(encoded(copy, FlatSettings.ops(registries)));
        return new BiomeCopy.ReadBack(read.fills().stream()
                .map(fill -> fill.withoutDefaults(BlockStates.defaults(fill.block()))).toList(), read.decorations());
    }

    private static JsonObject encoded(Biome biome, RegistryOps<JsonElement> ops) {
        return FlatSettings.orThrow(Biome.DIRECT_CODEC.encodeStart(ops, biome)).getAsJsonObject();
    }

    private static Optional<Holder.Reference<Biome>> biome(HolderLookup.Provider registries, String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? Optional.empty()
                : registries.lookupOrThrow(Registries.BIOME).get(ResourceKey.create(Registries.BIOME, location));
    }
}
