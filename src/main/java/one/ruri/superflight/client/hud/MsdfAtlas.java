package one.ruri.superflight.client.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Loads and caches MSDF font atlases and glyph metrics. */
final class MsdfAtlas {
    private static final Logger LOG = ModLog.forClass(MsdfAtlas.class);
    private static final int[] ASCII_SIZES = new int[] {32, 64, 90, 128, 192, 256};
    private static final Map<String, Atlas> ATLASES = new HashMap<>();
    private static final Set<String> FAILED_ATLASES = new HashSet<>();

    private MsdfAtlas() {}

    private static Identifier atlasJson(String family, int size) {
        return Identifier.fromNamespaceAndPath("superflight", "textcov/" + family + "_" + size + ".json");
    }

    static Identifier atlasPng(String family, int size) {
        return Identifier.fromNamespaceAndPath("superflight", "textures/textcov/" + family + "_" + size + ".png");
    }

    private static Atlas atlas(String family, int size) {
        String key = family + "_" + size;
        Atlas cached = ATLASES.get(key);
        if (cached != null) {
            return cached;
        }

        if (FAILED_ATLASES.contains(key)) {
            return null;
        }

        try {
            Optional<Resource> resource =
                    Minecraft.getInstance().getResourceManager().getResource(atlasJson(family, size));
            if (resource.isEmpty()) {
                return null;
            }

            try (BufferedReader reader = resource.get().openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                JsonObject atlasJson = root.getAsJsonObject("atlas");
                int width = atlasJson.get("width").getAsInt();
                int height = atlasJson.get("height").getAsInt();
                Map<Integer, Glyph> glyphs = new HashMap<>();
                if (root.has("glyphs")) {
                    readGlyphs(root.getAsJsonArray("glyphs"), glyphs);
                } else if (root.has("variants")) {
                    JsonArray variants = root.getAsJsonArray("variants");

                    for (int i = 0; i < variants.size(); i++) {
                        JsonObject variant = variants.get(i).getAsJsonObject();
                        if (variant.has("glyphs")) {
                            readGlyphs(variant.getAsJsonArray("glyphs"), glyphs);
                        }
                    }
                }

                Atlas result = new Atlas(family, size, width, height, glyphs);
                ATLASES.put(key, result);
                return result;
            }
        } catch (IOException | RuntimeException e) {
            if (FAILED_ATLASES.add(key)) {
                LOG.warn("MSDF atlas {} unavailable: {}", key, e.toString());
            }

            return null;
        }
    }

    private static void readGlyphs(JsonArray array, Map<Integer, Glyph> target) {
        for (int i = 0; i < array.size(); i++) {
            JsonObject glyph = array.get(i).getAsJsonObject();
            JsonObject plane = glyph.getAsJsonObject("planeBounds");
            JsonObject box = glyph.getAsJsonObject("atlasBounds");
            if (plane != null && box != null) {
                target.put(
                        glyph.get("unicode").getAsInt(),
                        new Glyph(
                                glyph.get("advance").getAsFloat(),
                                plane.get("left").getAsFloat(),
                                plane.get("bottom").getAsFloat(),
                                plane.get("right").getAsFloat(),
                                plane.get("top").getAsFloat(),
                                box.get("left").getAsFloat(),
                                box.get("bottom").getAsFloat(),
                                box.get("right").getAsFloat(),
                                box.get("top").getAsFloat()));
            } else if (glyph.has("advance")) {
                target.put(
                        glyph.get("unicode").getAsInt(),
                        new Glyph(glyph.get("advance").getAsFloat(), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
            }
        }
    }

    private static int nearest(int[] sizes, float physicalSize) {
        int best = sizes[0];
        float bestRatio = 3.4028235E38F;

        for (int size : sizes) {
            float ratio = Math.max(physicalSize / size, size / physicalSize);
            if (ratio < bestRatio) {
                bestRatio = ratio;
                best = size;
            }
        }

        return best;
    }

    static Atlas atlasFor(int codepoint, float physicalSize) {
        Atlas ascii = atlas("ascii", nearest(ASCII_SIZES, physicalSize));
        if (ascii != null && ascii.glyphs().containsKey(codepoint)) {
            return ascii;
        }

        return null;
    }

    static float guiScale() {
        return (float) Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale());
    }

    record Atlas(String family, int emSize, int width, int height, Map<Integer, Glyph> glyphs) {}

    record Glyph(
            float advance,
            float planeLeft,
            float planeBottom,
            float planeRight,
            float planeTop,
            float atlasLeft,
            float atlasBottom,
            float atlasRight,
            float atlasTop) {}
}
