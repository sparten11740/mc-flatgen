package dev.flatgen.gametest;

import static dev.flatgen.gametest.FlatgenTests.check;

import com.google.gson.JsonElement;
import dev.flatgen.mc.BlockStates;
import dev.flatgen.mc.FlatSettings;
import dev.flatgen.mc.StateBiomes;
import dev.flatgen.preset.rules.Dimension;
import dev.flatgen.preset.rules.Layer;
import dev.flatgen.preset.rules.Preset;
import dev.flatgen.states.rules.BiomeCopy;
import dev.flatgen.states.rules.FillFeatures;
import dev.flatgen.states.rules.StatePack;
import dev.flatgen.states.rules.StateRows;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * Stated layers (F34) as the game takes the data pack that keeps them: a copy of a biome with their fills is a biome
 * the game reads, superflat fills the stated rows from it, and the copy reads back as the stated layers.
 */
final class StateGameTests {
    private static final Map<String, String> TOP_SLAB = Map.of("type", "top", "waterlogged", "true");
    /** Bedrock under a waterlogged top slab under snow eight layers deep. */
    private static final List<Layer> STATED = List.of(new Layer("minecraft:bedrock", 1),
            new Layer("minecraft:oak_slab", 1, TOP_SLAB), new Layer("minecraft:snow", 2, Map.of("layers", "8")));

    private StateGameTests() {
    }

    static Map<String, Consumer<GameTestHelper>> tests() {
        Map<String, Consumer<GameTestHelper>> tests = new LinkedHashMap<>();
        tests.put("a biome copied with stated rows is a biome the game reads, and superflat fills the rows from it",
                StateGameTests::superflatFillsTheRows);
        tests.put("a stack of stated layers alone is not the void world, so superflat fills it too",
                StateGameTests::statedAloneIsNoVoid);
        tests.put("a copy reads back as the stated rows, as the player set them, and the decorations",
                StateGameTests::copyReadsBack);
        tests.put("a biome's part of the pack has the tags the biome is in", StateGameTests::partHasTheBiomesTags);
        return tests;
    }

    private static void superflatFillsTheRows(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        List<StateRows.Fill> filled = filled(STATED, registries);
        check(filled.equals(StateRows.fills(STATED)), "superflat fills " + filled + ", not " + StateRows.fills(STATED)
                + ", from the pack's fills " + StateBiomes.part(registries, Dimension.OVERWORLD, "minecraft:plains",
                StateRows.fills(STATED), false).fills());
    }

    private static void statedAloneIsNoVoid(GameTestHelper helper) {
        List<Layer> slabsAlone = List.of(new Layer("minecraft:oak_slab", 3, TOP_SLAB));
        List<StateRows.Fill> filled = filled(slabsAlone, helper.getLevel().registryAccess());
        check(filled.equals(StateRows.fills(slabsAlone)), "superflat fills " + filled + " of a stack of slabs alone");
    }

    private static void copyReadsBack(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        List<StateRows.Fill> fills = StateRows.fills(STATED);
        BiomeCopy.ReadBack bare = StateBiomes.readBack(copy(fills, false, registries), registries);
        check(bare.equals(new BiomeCopy.ReadBack(fills, false)), "a copy without decorations reads back as " + bare);
        BiomeCopy.ReadBack decorated = StateBiomes.readBack(copy(fills, true, registries), registries);
        check(decorated.equals(new BiomeCopy.ReadBack(fills, true)), "a decorated copy reads back as " + decorated);
    }

    private static void partHasTheBiomesTags(GameTestHelper helper) {
        StatePack.Part part = StateBiomes.part(helper.getLevel().registryAccess(), Dimension.OVERWORLD,
                "minecraft:plains", StateRows.fills(STATED), false);
        check(part.tags().contains("minecraft:is_overworld"), "plains' part has the tags " + part.tags());
    }

    /** The stated rows superflat fills, from the layers' stand-ins and a copy of plains with their fills. */
    private static List<StateRows.Fill> filled(List<Layer> layers, HolderLookup.Provider registries) {
        Holder<Biome> copy = Holder.direct(copy(StateRows.fills(layers), false, registries));
        Preset standIns = new Preset("", "", StateRows.standIns(layers), "minecraft:plains", Optional.empty(), true,
                false, Map.of());
        FlatLevelGeneratorSettings settings = FlatSettings.toSettings(standIns, registries);
        FlatLevelGeneratorSettings onTheCopy = settings.withBiomeAndLayers(settings.getLayersInfo(), Optional.empty(),
                copy);
        return fills(onTheCopy.adjustGenerationSettings(copy), registries);
    }

    /** A copy of plains with these fills, as the game reads it from the pack. */
    private static Biome copy(List<StateRows.Fill> fills, boolean decorations, HolderLookup.Provider registries) {
        StatePack.Part part = StateBiomes.part(registries, Dimension.OVERWORLD, "minecraft:plains", fills,
                decorations);
        RegistryOps<JsonElement> ops = FlatSettings.ops(registries);
        return FlatSettings.orThrow(Biome.DIRECT_CODEC.parse(ops,
                BiomeCopy.of(part.encoded(), part.firstStep(), part.fills(), decorations)));
    }

    /** The fills among the first step's features, each with only what differs from its block's defaults. */
    private static List<StateRows.Fill> fills(BiomeGenerationSettings generation, HolderLookup.Provider registries) {
        RegistryOps<JsonElement> ops = FlatSettings.ops(registries);
        return generation.features().stream().limit(1).flatMap(HolderSet::stream)
                .map(feature -> FlatSettings.orThrow(PlacedFeature.DIRECT_CODEC.encodeStart(ops, feature.value())))
                .map(FillFeatures::read).flatMap(Optional::stream)
                .map(fill -> fill.withoutDefaults(BlockStates.defaults(fill.block()))).toList();
    }
}
