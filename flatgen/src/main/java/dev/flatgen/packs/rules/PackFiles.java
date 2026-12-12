package dev.flatgen.packs.rules;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.flatgen.json.rules.JsonFields;
import dev.flatgen.preset.rules.Ids;
import java.util.List;

/** How the data packs Flatgen writes lay out their files: their {@code pack.mcmeta} and where a file of an id lies. */
public final class PackFiles {
    /** The namespace of what Flatgen's packs add. */
    public static final String NAMESPACE = "flatgen";
    /**
     * The first data pack format whose game reads the formats a pack takes as a range, {@code min_format} to {@code
     * max_format}, rather than {@code pack_format} with {@code supported_formats}.
     */
    static final int RANGED_FROM_DATA_FORMAT = 82;

    private PackFiles() {
    }

    /**
     * A version's pack formats.
     *
     * @param resources the resource pack format, its major version
     * @param data      the data pack format, its major version
     * @param dataMinor the data pack format's minor version, 0 for a version before formats had them
     */
    public record Formats(int resources, int data, int dataMinor) {
    }

    /**
     * The {@code pack.mcmeta} of a pack that is both: the formats it takes, from the resource pack's to the data's. A
     * range reaching below the first format read as one also names those formats the old way, as the game refuses the
     * pack otherwise (1.21.9 to 1.21.11, whose resource formats are below it).
     */
    public static String mcmeta(Formats formats, String description) {
        return JsonFields.PRETTY.toJson(metadata(formats, description));
    }

    private static JsonObject metadata(Formats formats, String description) {
        JsonObject about = new JsonObject();
        if (formats.data() >= RANGED_FROM_DATA_FORMAT) {
            JsonArray top = new JsonArray();
            top.add(formats.data());
            top.add(formats.dataMinor());
            about.addProperty("min_format", formats.resources());
            about.add("max_format", top);
            if (formats.resources() < RANGED_FROM_DATA_FORMAT) {
                JsonArray old = new JsonArray();
                old.add(formats.resources());
                old.add(RANGED_FROM_DATA_FORMAT - 1);
                about.addProperty("pack_format", formats.resources());
                about.add("supported_formats", old);
            }
        } else {
            JsonArray supported = new JsonArray();
            supported.add(Math.min(formats.resources(), formats.data()));
            supported.add(Math.max(formats.resources(), formats.data()));
            about.addProperty("pack_format", formats.data());
            about.add("supported_formats", supported);
        }
        about.addProperty("description", description);
        JsonObject mcmeta = new JsonObject();
        mcmeta.add("pack", about);
        return mcmeta;
    }

    /** The {@code pack.mcmeta} of a data pack alone, which takes the data pack format only. */
    public static String dataMcmeta(Formats formats, String description) {
        return dataMcmeta(formats, description, List.of());
    }

    /** A resource a pack hides from lower packs, by the game's namespace and path patterns. */
    public record Filter(String namespace, String path) {
    }

    /** A data pack's metadata with its optional resource filters. */
    public static String dataMcmeta(Formats formats, String description, List<Filter> filters) {
        Formats data = new Formats(formats.data(), formats.data(), formats.dataMinor());
        JsonObject metadata = metadata(data, description);
        if (!filters.isEmpty()) {
            JsonArray blocked = new JsonArray();
            for (Filter rule : filters) {
                JsonObject match = new JsonObject();
                match.addProperty("namespace", rule.namespace());
                match.addProperty("path", rule.path());
                blocked.add(match);
            }
            JsonObject filter = new JsonObject();
            filter.add("block", blocked);
            metadata.add("filter", filter);
        }
        return JsonFields.PRETTY.toJson(metadata);
    }

    /** Where a data pack keeps the JSON file of an id of this kind, such as {@code worldgen/biome}. */
    public static String path(String kind, String id) {
        return "data/" + Ids.namespace(id) + "/" + kind + "/" + Ids.path(id) + ".json";
    }
}
