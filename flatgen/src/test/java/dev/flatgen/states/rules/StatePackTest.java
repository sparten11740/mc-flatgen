package dev.flatgen.states.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.flatgen.packs.rules.PackFiles;
import dev.flatgen.preset.rules.Dimension;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The data pack that keeps a world's stated layers: its files, and a folder named for them. */
class StatePackTest {
    private static final PackFiles.Formats FORMATS = new PackFiles.Formats(34, 48, 0);
    private static final JsonObject PLAINS = json("{\"temperature\": 0.8, \"features\": []}");
    private static final StatePack.Part OVERWORLD = new StatePack.Part(Dimension.OVERWORLD, "minecraft:plains", PLAINS,
            new JsonArray(), List.of("minecraft:is_overworld", "minecraft:has_structure/village_plains"),
            fills("{\"type\": \"minecraft:fill_layer\", \"height\": 3}"), false);
    private static final StatePack.Part NETHER = new StatePack.Part(Dimension.NETHER, "minecraft:plains", PLAINS,
            new JsonArray(), List.of("minecraft:is_overworld"),
            fills("{\"type\": \"minecraft:fill_layer\", \"height\": 31}"), true);

    @Test
    void filterAloneLeavesOnlyTheOverworldToTheEditor() {
        StatePack.Folder pack = StatePack.of(new PackFiles.Formats(15, 15, 0), List.of(),
                Set.of(Dimension.OVERWORLD));
        assertTrue(StatePack.isPackId(pack.id()));
        assertTrue(StatePack.overrides(pack.id(), Dimension.OVERWORLD));
        assertTrue(pack.name().matches("flatgen-superflat-[0-9a-f]{12}"), pack.name());
        assertEquals(Set.of("pack.mcmeta"), pack.files().keySet());
        JsonObject metadata = json(pack.files().get("pack.mcmeta"));
        assertEquals(15, metadata.getAsJsonObject("pack").get("pack_format").getAsInt());
        JsonArray blocked = metadata.getAsJsonObject("filter").getAsJsonArray("block");
        assertEquals(1, blocked.size());
        JsonObject rule = blocked.get(0).getAsJsonObject();
        String namespace = rule.get("namespace").getAsString();
        String path = rule.get("path").getAsString();
        assertTrue("minecraft".matches(namespace));
        assertFalse("anothermod".matches(namespace));
        assertTrue("dimension/overworld.json".matches(path));
        assertFalse("dimension/overworldXjson".matches(path));
        assertFalse("dimension/the_nether.json".matches(path));
        assertFalse("dimension/the_end.json".matches(path));
        assertFalse("dimension_type/overworld.json".matches(path));
    }

    @Test
    void hidesEachOverriddenDimensionAndIsKnownByItsIdForIt() {
        StatePack.Folder pack = StatePack.of(FORMATS, List.of(NETHER), Set.of(Dimension.END, Dimension.NETHER));
        assertTrue(StatePack.isPackId(pack.id()), pack.id());
        assertFalse(StatePack.overrides(pack.id(), Dimension.OVERWORLD));
        assertTrue(StatePack.overrides(pack.id(), Dimension.NETHER));
        assertTrue(StatePack.overrides(pack.id(), Dimension.END));
        assertFalse(StatePack.overrides("file/my-nether-pack", Dimension.NETHER));
        List<String> paths = json(pack.files().get("pack.mcmeta")).getAsJsonObject("filter").getAsJsonArray("block")
                .asList().stream().map(rule -> rule.getAsJsonObject().get("path").getAsString()).toList();
        assertEquals(List.of("^dimension/the_nether\\.json$", "^dimension/the_end\\.json$"), paths);
    }

    @Test
    void filteringKeepsBlockStatesAndChangesThePackIdForReload() {
        var formats = new PackFiles.Formats(97, 121, 0);
        var parts = List.of(OVERWORLD, NETHER);
        var original = StatePack.of(formats, parts);
        var filtered = StatePack.of(formats, parts, Set.of(Dimension.OVERWORLD));
        assertFalse(StatePack.overrides(original.id(), Dimension.OVERWORLD));
        assertFalse(json(original.files().get("pack.mcmeta")).has("filter"));
        assertNotEquals(original.id(), filtered.id());
        assertEquals(original.dataFiles(), filtered.dataFiles());
        JsonObject metadata = json(filtered.files().get("pack.mcmeta"));
        assertEquals("[121,0]", metadata.getAsJsonObject("pack").get("max_format").toString());
        assertTrue(metadata.has("filter"));
    }

    @Test
    void holdsItsMetaACopyOfEachDimensionsBiomeAndTheCopiesPlacesInItsTags() {
        assertEquals(Set.of("pack.mcmeta",
                "data/flatgen/worldgen/biome/overworld/minecraft/plains.json",
                "data/flatgen/worldgen/biome/nether/minecraft/plains.json",
                "data/minecraft/tags/worldgen/biome/is_overworld.json",
                "data/minecraft/tags/worldgen/biome/has_structure/village_plains.json"),
                StatePack.of(FORMATS, List.of(OVERWORLD, NETHER)).files().keySet());
    }

    @Test
    void writesEachCopyWithItsFillsAndADataPackMeta() {
        Map<String, String> files = StatePack.of(FORMATS, List.of(NETHER)).files();
        assertEquals(BiomeCopy.of(PLAINS, new JsonArray(), NETHER.fills(), true),
                json(files.get("data/flatgen/worldgen/biome/nether/minecraft/plains.json")));
        assertEquals("[48,48]", json(files.get("pack.mcmeta")).getAsJsonObject("pack").get("supported_formats")
                .toString());
    }

    @Test
    void addsEachCopyToTheBiomesTagsWithoutReplacingThem() {
        assertEquals(json("""
                {"replace": false, "values": ["flatgen:overworld/minecraft/plains", "flatgen:nether/minecraft/plains"]}
                """), json(StatePack.of(FORMATS, List.of(OVERWORLD, NETHER)).files()
                .get("data/minecraft/tags/worldgen/biome/is_overworld.json")));
    }

    @Test
    void namesItsFolderForItsFilesSoThatAChangeIsANewPack() {
        String folder = StatePack.of(FORMATS, List.of(OVERWORLD)).name();
        assertTrue(folder.matches("flatgen-[0-9a-f]{12}"), folder);
        assertEquals(folder, StatePack.of(FORMATS, List.of(OVERWORLD)).name());
        assertNotEquals(folder, StatePack.of(FORMATS, List.of(NETHER)).name());
        assertEquals("Flatgen block layers", JsonParser.parseString(StatePack.of(FORMATS, List.of(OVERWORLD)).files()
                .get("pack.mcmeta")).getAsJsonObject().getAsJsonObject("pack").get("description").getAsString());
    }

    @Test
    void isKnownByTheIdTheGameGivesItsFolder() {
        StatePack.Folder pack = StatePack.of(FORMATS, List.of(OVERWORLD));
        assertEquals("file/" + pack.name(), pack.id());
        assertTrue(StatePack.isPackId(pack.id()));
        assertFalse(StatePack.isPackId("file/other"));
        assertFalse(StatePack.isPackId("vanilla"));
    }

    /** A fill as the game would write it, its state left out, which the pack only passes on. */
    private static JsonArray fills(String feature) {
        return JsonParser.parseString("[{\"feature\": " + feature + ", \"placement\": []}]").getAsJsonArray();
    }

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }
}
