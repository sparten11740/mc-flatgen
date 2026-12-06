package dev.flatgen.packs.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** A data pack's pack.mcmeta in a version's formats, and where its files lie. */
class PackFilesTest {
    @Test
    void saysItsDataFormatAndTakesTheResourceOneToo() {
        JsonObject about = about(PackFiles.mcmeta(new PackFiles.Formats(34, 48, 0), "Tall flat"));
        assertEquals(48, about.get("pack_format").getAsInt());
        assertEquals("[34,48]", about.get("supported_formats").toString());
        assertEquals("Tall flat", about.get("description").getAsString());
    }

    @Test
    void namesItsFormatsAsARangeForAVersionThatReadsOne() {
        JsonObject about = about(PackFiles.mcmeta(new PackFiles.Formats(84, 101, 1), "Tall flat"));
        assertEquals(84, about.get("min_format").getAsInt());
        assertEquals("[101,1]", about.get("max_format").toString());
        assertEquals(null, about.get("pack_format"));
    }

    @Test
    void namesTheOldFormatsTooWhereTheRangeReachesBelowTheFirstReadAsOne() {
        JsonObject about = about(PackFiles.mcmeta(new PackFiles.Formats(75, 94, 1), "Tall flat"));
        assertEquals(75, about.get("min_format").getAsInt());
        assertEquals("[94,1]", about.get("max_format").toString());
        assertEquals(75, about.get("pack_format").getAsInt());
        assertEquals("[75,81]", about.get("supported_formats").toString());
    }

    @Test
    void takesOnlyTheDataFormatForADataPackAlone() {
        assertEquals("[48,48]", about(PackFiles.dataMcmeta(new PackFiles.Formats(34, 48, 0), "Layers"))
                .get("supported_formats").toString());
        JsonObject ranged = about(PackFiles.dataMcmeta(new PackFiles.Formats(75, 94, 1), "Layers"));
        assertEquals(94, ranged.get("min_format").getAsInt());
        assertEquals("[94,1]", ranged.get("max_format").toString());
    }

    @Test
    void keepsAFileOfAnIdUnderItsNamespace() {
        assertEquals("data/minecraft/tags/worldgen/biome/has_structure/village_plains.json",
                PackFiles.path("tags/worldgen/biome", "minecraft:has_structure/village_plains"));
        assertEquals("data/flatgen/worldgen/biome/overworld/minecraft/plains.json",
                PackFiles.path("worldgen/biome", "flatgen:overworld/minecraft/plains"));
    }

    private static JsonObject about(String mcmeta) {
        return JsonParser.parseString(mcmeta).getAsJsonObject().getAsJsonObject("pack");
    }
}
