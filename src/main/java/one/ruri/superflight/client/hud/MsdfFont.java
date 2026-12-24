package one.ruri.superflight.client.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.render.HudQuads;
import one.ruri.superflight.client.render.MachPipelines;
import one.ruri.superflight.client.render.MachRender;
import org.joml.Matrix3x2f;

public final class MsdfFont {
    private static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("msdf_text", "core/mach_msdf_text", true, false);
    private static boolean broken;
    private static float trackedEm;
    private static final List<float[]> STAGE_GLYPHS = new ArrayList<>();
    private static Identifier STAGE_ATLAS;
    private static int STAGE_ATLAS_W;
    private static int STAGE_ATLAS_H;

    private MsdfFont() {}

    public static void onRegisterShaders(ResourceProvider resourceProvider) {}

    public static boolean available() {
        return !broken;
    }

    public static boolean supports(String text, float size) {
        if (text != null && !text.isEmpty()) {
            float physical = size * MsdfAtlas.guiScale();

            for (int i = 0; i < text.length(); i++) {
                MsdfAtlas.Atlas atlas = MsdfAtlas.atlasFor(text.charAt(i), physical);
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
            float physical = size * MsdfAtlas.guiScale();
            float total = 0.0F;

            for (int i = 0; i < text.length(); i++) {
                MsdfAtlas.Atlas atlas = MsdfAtlas.atlasFor(text.charAt(i), physical);
                if (atlas != null) {
                    MsdfAtlas.Glyph glyph = atlas.glyphs().get(Integer.valueOf(text.charAt(i)));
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
        return drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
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
            return drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            trackedEm = 0.0F;
        }
    }

    public static boolean drawTintFree(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        MsdfEffects.fxTintSuppressed = true;

        try {
            return drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            MsdfEffects.fxTintSuppressed = false;
        }
    }

    public static boolean drawFlowFree(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        MsdfEffects.fxFlowSuppressed = true;

        try {
            return drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            MsdfEffects.fxFlowSuppressed = false;
        }
    }

    public static boolean drawPlain(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        MsdfEffects.fxSuppressed = true;

        try {
            return drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            MsdfEffects.fxSuppressed = false;
        }
    }

    public static List<float[]> stageGlyphs() {
        return STAGE_GLYPHS;
    }

    public static Identifier stageAtlasId() {
        return STAGE_ATLAS == null ? MsdfAtlas.atlasPng("ascii", 64) : STAGE_ATLAS;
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
        MsdfEffects.stageFxEnabled = true;
        MsdfEffects.stageFxLevel = level;
        MsdfEffects.stageFxPulse = pulse;
        MsdfEffects.stageFxSoft = soft ? 1.0F : 0.0F;
        MsdfEffects.stageFxPad = soft ? 1.0F : 2.5F;
        STAGE_GLYPHS.clear();
        float flowTime = (float) (System.currentTimeMillis() % 1000000L) / 1000.0F;
        boolean drawn = drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, flowTime, 300.0F);
        MsdfEffects.stageFxEnabled = false;
        MsdfEffects.stageFxPad = 0.0F;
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

        float grid = MsdfAtlas.guiScale();
        float renderEm = size * grid;
        float poseScale = UiScale.poseScale(graphics);
        boolean plain = MsdfEffects.fxSuppressed;
        float slideX = plain ? 0.0F : MsdfEffects.fxSlideX * poseScale;
        float slideY = plain ? 0.0F : MsdfEffects.fxSlideY * poseScale;
        byte[] uniformBytes = MsdfEffects.hudUniforms(
                color,
                flowTime,
                flowAmount,
                marqueeAmount,
                rimAmount,
                flowScale,
                0.0F,
                0.0F,
                MsdfEffects.outlineWidth(size, poseScale),
                grid,
                slideX,
                slideY);
        MsdfEffects.diagFx(flowTime);
        return drawPenRuns(graphics, uniformBytes, text, x, baselineY, renderEm, grid, slideX, slideY);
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
            MsdfAtlas.Atlas runAtlas = MsdfAtlas.atlasFor(text.charAt(start), renderEm);
            if (runAtlas == null) {
                index++;
            } else {
                while (index < text.length()) {
                    MsdfAtlas.Atlas current = MsdfAtlas.atlasFor(text.charAt(index), renderEm);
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
                    MsdfAtlas.Glyph glyph = runAtlas.glyphs().get(Integer.valueOf(run.charAt(i)));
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

        float grid = MsdfAtlas.guiScale();
        float renderEm = size * grid;
        float poseScale = UiScale.poseScale(graphics);
        float slideX = MsdfEffects.fxSlideX * poseScale;
        float slideY = MsdfEffects.fxSlideY * poseScale;
        float pen = Math.round(x * grid);
        float baselinePhysical = Math.round(baselineY * grid);
        boolean any = false;

        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            MsdfAtlas.Atlas atlas = MsdfAtlas.atlasFor(ch, renderEm);
            if (atlas != null) {
                MsdfAtlas.Glyph glyph = atlas.glyphs().get(Integer.valueOf(ch));
                if (glyph != null) {
                    byte[] uniformBytes = MsdfEffects.hudUniforms(
                            color,
                            time,
                            1.0F,
                            0.0F,
                            0.0F,
                            300.0F,
                            i + 1,
                            i,
                            MsdfEffects.outlineWidth(size, poseScale),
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
            MsdfAtlas.Atlas atlas,
            float pen,
            float baselinePhysical,
            float renderEm,
            float grid,
            float slideX,
            float slideY) {
        TextureHandle texture = Minecraft.getInstance()
                .getTextureManager()
                .getTexture(MsdfAtlas.atlasPng(atlas.family(), atlas.emSize()));
        TextureSetup setup = TextureSetup.singleTexture(texture.textureView(), MachRender.linearClampSampler());
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        List<float[]> quads = new ArrayList<>();
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;

        for (int i = 0; i < run.length(); i++) {
            MsdfAtlas.Glyph glyph = atlas.glyphs().get(Integer.valueOf(run.charAt(i)));
            if (glyph != null) {
                if (!(glyph.planeRight() <= glyph.planeLeft()) && !(glyph.planeTop() <= glyph.planeBottom())) {
                    float wantPad = Math.max(MsdfEffects.stageFxPad, 0.0F);
                    float atlasPad = wantPad > 0.0F
                            ? Math.min(3.0F, wantPad * grid * atlas.emSize() / Math.max(1.0F, renderEm))
                            : 0.0F;
                    float pad = atlasPad * renderEm / (grid * atlas.emSize());
                    if (MsdfEffects.stageFxEnabled) {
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
                        STAGE_ATLAS = MsdfAtlas.atlasPng(atlas.family(), atlas.emSize());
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
        HudQuads.submitHudMesh(graphics, PIPELINE, setup, rawBounds, uniformBytes, consumer -> {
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
}
