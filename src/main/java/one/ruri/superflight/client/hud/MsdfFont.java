package one.ruri.superflight.client.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.MachRender;
import org.joml.Matrix3x2f;
import org.slf4j.Logger;

public final class MsdfFont {
    private static final Logger LOG = ModLog.forClass(MsdfFont.class);
    private static final GuiPipeline PIPELINE =
            MachRender.createHudPipeline("msdf_text", "core/mach_msdf_text", true, false);
    private static final int[] ASCII_SIZES = new int[] {32, 64, 90, 128, 192, 256};
    private static final Map<String, MsdfFont.Atlas> ATLASES = new HashMap<>();
    private static final Set<String> FAILED_ATLASES = new HashSet<>();
    private static boolean broken;
    private static float trackedEm;
    private static boolean fxSuppressed;
    private static boolean fxTintSuppressed;
    private static boolean fxFlowSuppressed;
    private static boolean stageFxEnabled;
    private static float stageFxLevel;
    private static float stageFxPulse;
    private static float stageFxSoft;
    private static float stageFxPad;
    private static boolean outlined;
    private static float fxFlow;
    private static float fxGlitch;
    private static float fxRedness;
    private static float fxSlideX;
    private static float fxSlideY;
    private static float fxTime;
    private static float fxFlowPhase;
    private static float fxWarp;
    private static float fxHeat;
    private static float fxHeatAlpha = 1.0F;
    private static float fxOffline;
    private static float fxWipe = 1.0F;
    private static float fxWipeFlash;
    private static float fxWipeX0;
    private static float fxWipeX1;
    private static long lastFxDiagMs;
    private static final List<float[]> STAGE_GLYPHS = new ArrayList<>();
    private static Identifier STAGE_ATLAS;
    private static int STAGE_ATLAS_W;
    private static int STAGE_ATLAS_H;

    private MsdfFont() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static boolean available() {
        return !broken;
    }

    private static Identifier atlasJson(String family, int size) {
        return Identifier.fromNamespaceAndPath("superflight", "textcov/" + family + "_" + size + ".json");
    }

    private static Identifier atlasPng(String family, int size) {
        return Identifier.fromNamespaceAndPath("superflight", "textures/textcov/" + family + "_" + size + ".png");
    }

    private static MsdfFont.Atlas atlas(String family, int size) {
        String key = family + "_" + size;
        MsdfFont.Atlas cached = ATLASES.get(key);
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
                Map<Integer, MsdfFont.Glyph> glyphs = new HashMap<>();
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

                MsdfFont.Atlas result = new MsdfFont.Atlas(family, size, width, height, glyphs);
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

    private static void readGlyphs(JsonArray array, Map<Integer, MsdfFont.Glyph> target) {
        for (int i = 0; i < array.size(); i++) {
            JsonObject glyph = array.get(i).getAsJsonObject();
            JsonObject plane = glyph.getAsJsonObject("planeBounds");
            JsonObject box = glyph.getAsJsonObject("atlasBounds");
            if (plane != null && box != null) {
                target.put(
                        glyph.get("unicode").getAsInt(),
                        new MsdfFont.Glyph(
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
                        new MsdfFont.Glyph(
                                glyph.get("advance").getAsFloat(), 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F));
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

    private static MsdfFont.Atlas atlasFor(int codepoint, float physicalSize) {
        MsdfFont.Atlas ascii = atlas("ascii", nearest(ASCII_SIZES, physicalSize));
        if (ascii != null && ascii.glyphs().containsKey(codepoint)) {
            return ascii;
        }

        return null;
    }

    private static float guiScale() {
        return (float) Math.max(1.0, Minecraft.getInstance().getWindow().getGuiScale());
    }

    public static boolean supports(String text, float size) {
        if (text != null && !text.isEmpty()) {
            float physical = size * guiScale();

            for (int i = 0; i < text.length(); i++) {
                MsdfFont.Atlas atlas = atlasFor(text.charAt(i), physical);
                if (atlas == null || !atlas.glyphs().containsKey(Integer.valueOf(text.charAt(i)))) {
                    return false;
                }
            }

            return true;
        } else {
            return true;
        }
    }

    public static float width(String text, float size) {
        if (text != null && !text.isEmpty()) {
            float physical = size * guiScale();
            float total = 0.0F;

            for (int i = 0; i < text.length(); i++) {
                MsdfFont.Atlas atlas = atlasFor(text.charAt(i), physical);
                if (atlas != null) {
                    MsdfFont.Glyph glyph = atlas.glyphs().get(Integer.valueOf(text.charAt(i)));
                    if (glyph != null) {
                        total += glyph.advance() * size;
                    }
                }
            }

            return total;
        } else {
            return 0.0F;
        }
    }

    public static boolean draw(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        return drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, fxTime, 300.0F);
    }

    public static boolean drawTracked(
            GuiGraphicsExtractor graphics,
            String text,
            float x,
            float baselineY,
            float size,
            int color,
            float trackingEm) {
        trackedEm = trackingEm;

        try {
            return drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, fxTime, 300.0F);
        } finally {
            trackedEm = 0.0F;
        }
    }

    public static boolean drawTintFree(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        fxTintSuppressed = true;

        try {
            return drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, fxTime, 300.0F);
        } finally {
            fxTintSuppressed = false;
        }
    }

    public static boolean drawFlowFree(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        fxFlowSuppressed = true;

        try {
            return drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, fxTime, 300.0F);
        } finally {
            fxFlowSuppressed = false;
        }
    }

    public static boolean drawPlain(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        fxSuppressed = true;

        try {
            return drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, fxTime, 300.0F);
        } finally {
            fxSuppressed = false;
        }
    }

    /** Puts a dark edge around all text until it is turned off again, so light text stays readable on a bright sky. */
    public static void setOutlined(boolean enabled) {
        outlined = enabled;
    }

    private static float outlineWidth(float size, float poseScale) {
        return outlined ? Math.max(0.3F, size * 0.04F) * poseScale * FxConfig.hudOutline() : 0.0F;
    }

    public static void setHeat(float heat, float alpha) {
        fxHeat = heat;
        fxHeatAlpha = alpha;
    }

    public static void setOffline(float offline) {
        fxOffline = offline;
    }

    public static void setWarp(float warp) {
        fxWarp = warp;
    }

    public static void setFlowPhase(float phase) {
        fxFlowPhase = phase;
    }

    public static void setFrameFx(float flow, float glitch, float redness, float slideX, float slideY, float time) {
        fxFlow = flow;
        fxGlitch = glitch;
        fxRedness = redness;
        fxSlideX = slideX;
        fxSlideY = slideY;
        fxTime = time;
    }

    private static void diagFx(float flowTime) {
        long now = System.currentTimeMillis();
        if (now - lastFxDiagMs >= 1000L) {
            lastFxDiagMs = now;
            boolean superUniform = true;
            boolean redUniform = true;
            LOG.debug(
                    "[msdf] t={} super={} red={} uniforms(super={}, red={})",
                    new Object[] {Math.round(flowTime * 100.0F) / 100.0F, fxFlow, fxRedness, superUniform, redUniform});
        }
    }

    public static void setWipe(float wipe, float flash, float x0, float x1) {
        fxWipe = wipe;
        fxWipeFlash = flash;
        fxWipeX0 = x0;
        fxWipeX1 = x1;
    }

    public static void resetWipe() {
        fxWipe = 1.0F;
        fxWipeFlash = 0.0F;
    }

    public static List<float[]> stageGlyphs() {
        return STAGE_GLYPHS;
    }

    public static Identifier stageAtlasId() {
        return STAGE_ATLAS == null ? atlasPng("ascii", 64) : STAGE_ATLAS;
    }

    public static int stageAtlasWidth() {
        return STAGE_ATLAS_W > 0 ? STAGE_ATLAS_W : 1024;
    }

    public static int stageAtlasHeight() {
        return STAGE_ATLAS_H > 0 ? STAGE_ATLAS_H : 1024;
    }

    public static boolean drawStage(
            GuiGraphicsExtractor graphics,
            String text,
            float x,
            float baselineY,
            float size,
            int color,
            float level,
            float pulse,
            boolean soft) {
        stageFxEnabled = true;
        stageFxLevel = level;
        stageFxPulse = pulse;
        stageFxSoft = soft ? 1.0F : 0.0F;
        stageFxPad = soft ? 1.0F : 2.5F;
        STAGE_GLYPHS.clear();
        float flowTime = (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
        boolean drawn = drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, flowTime, 300.0F);
        stageFxEnabled = false;
        stageFxPad = 0.0F;
        return drawn;
    }

    public static boolean drawFlow(
            GuiGraphicsExtractor graphics,
            String text,
            float x,
            float baselineY,
            float size,
            int color,
            float flowAmount,
            float marqueeAmount,
            float rimAmount,
            float flowTime,
            float flowScale) {
        return drawInternal(
                graphics, text, x, baselineY, size, color, flowAmount, marqueeAmount, rimAmount, flowTime, flowScale);
    }

    private static boolean drawInternal(
            GuiGraphicsExtractor graphics,
            String text,
            float x,
            float baselineY,
            float size,
            int color,
            float flowAmount,
            float marqueeAmount,
            float rimAmount,
            float flowTime,
            float flowScale) {
        if (broken || text == null || text.isEmpty()) {
            return false;
        }

        float grid = guiScale();
        float renderEm = size * grid;
        float poseScale = UiScale.poseScale(graphics);
        boolean plain = fxSuppressed;
        float slideX = plain ? 0.0F : fxSlideX * poseScale;
        float slideY = plain ? 0.0F : fxSlideY * poseScale;
        byte[] uniformBytes = hudUniforms(
                color,
                flowTime,
                flowAmount,
                marqueeAmount,
                rimAmount,
                flowScale,
                0.0F,
                0.0F,
                outlineWidth(size, poseScale),
                grid,
                slideX,
                slideY);
        diagFx(flowTime);
        return drawPenRuns(graphics, uniformBytes, text, x, baselineY, renderEm, grid, slideX, slideY);
    }

    private static byte[] hudUniforms(
            int color,
            float flowTime,
            float flowAmount,
            float marqueeAmount,
            float rimAmount,
            float flowScale,
            float effectMode,
            float effectSeed,
            float outlineWidth,
            float pixelScale,
            float slideX,
            float slideY) {
        boolean plain = fxSuppressed;
        boolean noFlow = plain || fxTintSuppressed;
        return MachRender.packFloats(
                (color >>> 16 & 0xFF) / 255.0F,
                (color >>> 8 & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F,
                (color >>> 24 & 0xFF) / 255.0F,
                slideX,
                slideY,
                fxWipeX0,
                fxWipeX1,
                flowTime,
                Math.max(0.0F, Math.min(1.0F, flowAmount)),
                Math.max(0.0F, Math.min(1.0F, marqueeAmount)),
                Math.max(0.0F, Math.min(1.0F, rimAmount)),
                Math.max(1.0F, flowScale),
                effectMode,
                effectSeed,
                stageFxEnabled ? 1.0F : 0.0F,
                stageFxLevel,
                stageFxPulse,
                stageFxSoft,
                outlineWidth,
                pixelScale,
                !noFlow && !fxFlowSuppressed ? fxFlow : 0.0F,
                fxFlowPhase,
                fxWarp,
                fxHeat,
                fxHeatAlpha,
                fxOffline,
                noFlow ? 0.0F : fxGlitch,
                plain ? 0.0F : fxRedness,
                plain ? 1.0F : fxWipe,
                plain ? 0.0F : fxWipeFlash,
                0.0F);
    }

    private static boolean drawPenRuns(
            GuiGraphicsExtractor graphics,
            byte[] uniformBytes,
            String text,
            float x,
            float baselineY,
            float renderEm,
            float grid,
            float slideX,
            float slideY) {
        boolean any = false;
        float pen = Math.round(x * grid);
        float baselinePhysical = Math.round(baselineY * grid);
        int index = 0;

        while (index < text.length()) {
            int start = index;
            MsdfFont.Atlas runAtlas = atlasFor(text.charAt(start), renderEm);
            if (runAtlas == null) {
                index++;
            } else {
                while (index < text.length()) {
                    MsdfFont.Atlas current = atlasFor(text.charAt(index), renderEm);
                    if (current == null || !current.equals(runAtlas)) {
                        break;
                    }

                    index++;
                }

                String run = text.substring(start, index);
                any |= drawRun(
                        graphics, uniformBytes, run, runAtlas, pen, baselinePhysical, renderEm, grid, slideX, slideY);
                float advance = 0.0F;

                for (int i = 0; i < run.length(); i++) {
                    MsdfFont.Glyph glyph = runAtlas.glyphs().get(Integer.valueOf(run.charAt(i)));
                    if (glyph != null) {
                        advance += glyph.advance() * renderEm + trackedEm * renderEm;
                    }
                }

                pen += advance;
            }
        }

        return any;
    }

    public static boolean drawDemo(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color, float time) {
        if (broken || text == null || text.isEmpty()) {
            return false;
        }

        float grid = guiScale();
        float renderEm = size * grid;
        float poseScale = UiScale.poseScale(graphics);
        float slideX = fxSlideX * poseScale;
        float slideY = fxSlideY * poseScale;
        float pen = Math.round(x * grid);
        float baselinePhysical = Math.round(baselineY * grid);
        boolean any = false;

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            MsdfFont.Atlas atlas = atlasFor(ch, renderEm);
            if (atlas != null) {
                MsdfFont.Glyph glyph = atlas.glyphs().get(Integer.valueOf(ch));
                if (glyph != null) {
                    byte[] uniformBytes = hudUniforms(
                            color,
                            time,
                            1.0F,
                            0.0F,
                            0.0F,
                            300.0F,
                            i + 1,
                            i,
                            outlineWidth(size, poseScale),
                            grid,
                            slideX,
                            slideY);
                    any |= drawRun(
                            graphics,
                            uniformBytes,
                            String.valueOf(ch),
                            atlas,
                            pen,
                            baselinePhysical,
                            renderEm,
                            grid,
                            slideX,
                            slideY);
                    pen += glyph.advance() * renderEm;
                }
            }
        }

        return any;
    }

    private static boolean drawRun(
            GuiGraphicsExtractor graphics,
            byte[] uniformBytes,
            String run,
            MsdfFont.Atlas atlas,
            float pen,
            float baselinePhysical,
            float renderEm,
            float grid,
            float slideX,
            float slideY) {
        TextureHandle texture =
                Minecraft.getInstance().getTextureManager().getTexture(atlasPng(atlas.family(), atlas.emSize()));
        TextureSetup setup = TextureSetup.singleTexture(texture.textureView(), MachRender.linearClampSampler());
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        List<float[]> quads = new ArrayList<>();
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        for (int i = 0; i < run.length(); i++) {
            MsdfFont.Glyph glyph = atlas.glyphs().get(Integer.valueOf(run.charAt(i)));
            if (glyph != null) {
                if (!(glyph.planeRight() <= glyph.planeLeft()) && !(glyph.planeTop() <= glyph.planeBottom())) {
                    float wantPad = Math.max(stageFxPad, 0.0F);
                    float atlasPad = wantPad > 0.0F
                            ? Math.min(3.0F, wantPad * grid * atlas.emSize() / Math.max(1.0F, renderEm))
                            : 0.0F;
                    float pad = atlasPad * renderEm / (grid * atlas.emSize());
                    if (stageFxEnabled) {
                        STAGE_GLYPHS.add(new float[] {
                            (pen + glyph.planeLeft() * renderEm) / grid,
                            (baselinePhysical - glyph.planeTop() * renderEm) / grid,
                            (pen + glyph.planeRight() * renderEm) / grid,
                            (baselinePhysical - glyph.planeBottom() * renderEm) / grid,
                            glyph.atlasLeft() / atlas.width(),
                            1.0F - glyph.atlasTop() / atlas.height(),
                            glyph.atlasRight() / atlas.width(),
                            1.0F - glyph.atlasBottom() / atlas.height()
                        });
                        STAGE_ATLAS = atlasPng(atlas.family(), atlas.emSize());
                        STAGE_ATLAS_W = atlas.width();
                        STAGE_ATLAS_H = atlas.height();
                    }

                    float left = (pen + glyph.planeLeft() * renderEm) / grid - pad;
                    float right = (pen + glyph.planeRight() * renderEm) / grid + pad;
                    float top = (baselinePhysical - glyph.planeTop() * renderEm) / grid - pad;
                    float bottom = (baselinePhysical - glyph.planeBottom() * renderEm) / grid + pad;
                    float u0 = (glyph.atlasLeft() - atlasPad) / atlas.width();
                    float u1 = (glyph.atlasRight() + atlasPad) / atlas.width();
                    float v0 = 1.0F - (glyph.atlasTop() + atlasPad) / atlas.height();
                    float v1 = 1.0F - (glyph.atlasBottom() - atlasPad) / atlas.height();
                    quads.add(new float[] {left, top, right, bottom, u0, v0, u1, v1});
                    minX = Math.min(minX, left);
                    minY = Math.min(minY, top);
                    maxX = Math.max(maxX, right);
                    maxY = Math.max(maxY, bottom);
                    pen += glyph.advance() * renderEm + trackedEm * renderEm;
                } else {
                    pen += glyph.advance() * renderEm + trackedEm * renderEm;
                }
            }
        }

        if (quads.isEmpty()) {
            return false;
        }

        float expandX = Math.max(1.0F, (float) Math.ceil(Math.abs(slideX)));
        float expandY = Math.max(1.0F, (float) Math.ceil(Math.abs(slideY)));
        ScreenRectangle rawBounds = new ScreenRectangle(
                (int) Math.floor(minX - expandX),
                (int) Math.floor(minY - expandY),
                Math.max(1, (int) Math.ceil(maxX - minX + expandX * 2.0F)),
                Math.max(1, (int) Math.ceil(maxY - minY + expandY * 2.0F)));
        // Read now, because the vertices are built later in the frame.
        int vertexColor = HudFx.fade(-1);
        MachRender.submitHudMesh(graphics, PIPELINE, setup, rawBounds, uniformBytes, consumer -> {
            for (float[] quad : quads) {
                consumer.addVertexWith2DPose(pose, quad[0], quad[1])
                        .setUv(quad[4], quad[5])
                        .setColor(vertexColor);
                consumer.addVertexWith2DPose(pose, quad[0], quad[3])
                        .setUv(quad[4], quad[7])
                        .setColor(vertexColor);
                consumer.addVertexWith2DPose(pose, quad[2], quad[3])
                        .setUv(quad[6], quad[7])
                        .setColor(vertexColor);
                consumer.addVertexWith2DPose(pose, quad[2], quad[1])
                        .setUv(quad[6], quad[5])
                        .setColor(vertexColor);
            }
        });
        return true;
    }

    private record Atlas(String family, int emSize, int width, int height, Map<Integer, MsdfFont.Glyph> glyphs) {}

    private record Glyph(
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
