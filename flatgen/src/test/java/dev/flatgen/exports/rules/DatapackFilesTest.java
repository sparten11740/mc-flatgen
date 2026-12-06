package dev.flatgen.exports.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.flatgen.packs.rules.PackFiles;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A datapack's files: the world preset under Flatgen's namespace, listed among the World Types, and its name. */
class DatapackFilesTest {
    private static final DatapackFiles.Pack PACK = new DatapackFiles.Pack(
            new PackFiles.Formats(34, 48, 0), "tall_flat", "Tall flat", "{\"dimensions\":{}}", Map.of());

    @Test
    void holdsThePackItsPresetTheTagAndTheName() {
        Map<String, String> files = DatapackFiles.of(PACK);
        assertEquals(List.of("pack.mcmeta", "data/flatgen/worldgen/world_preset/tall_flat.json",
                "data/minecraft/tags/worldgen/world_preset/normal.json", "assets/flatgen/lang/en_us.json"),
                List.copyOf(files.keySet()));
        assertEquals("{\"dimensions\":{}}", files.get("data/flatgen/worldgen/world_preset/tall_flat.json"));
        assertEquals("[\"flatgen:tall_flat\"]", json(files, "data/minecraft/tags/worldgen/world_preset/normal.json")
                .get("values").toString());
        assertEquals("Tall flat", json(files, "assets/flatgen/lang/en_us.json")
                .get("generator.flatgen.tall_flat").getAsString());
    }

    @Test
    void addsThePresetsFurtherFilesAfterItsOwn() {
        Map<String, String> files = DatapackFiles.of(new DatapackFiles.Pack(new PackFiles.Formats(34, 48, 0),
                "stated", "Stated", "{}", Map.of("data/flatgen/worldgen/biome/overworld/minecraft/plains.json", "{}")));
        assertEquals("data/flatgen/worldgen/biome/overworld/minecraft/plains.json", List.copyOf(files.keySet()).get(4));
    }

    private static JsonObject json(Map<String, String> files, String path) {
        return JsonParser.parseString(files.get(path)).getAsJsonObject();
    }
}
