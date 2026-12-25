package one.ruri.superflight.client.hud.text;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.server.packs.resources.ResourceProvider;
import one.ruri.superflight.client.hud.UiScale;
import one.ruri.superflight.client.render.gpu.MachPipelines;

public final class MsdfFont {
    static final GuiPipeline PIPELINE =
            MachPipelines.createHudPipeline("msdf_text", "core/mach_msdf_text", true, false);
    static boolean broken;
    static float trackedEm;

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
        return MsdfQuads.drawInternal(
                graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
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
            return MsdfQuads.drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            trackedEm = 0.0F;
        }
    }

    public static boolean drawTintFree(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        MsdfEffects.fxTintSuppressed = true;

        try {
            return MsdfQuads.drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            MsdfEffects.fxTintSuppressed = false;
        }
    }

    public static boolean drawFlowFree(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        MsdfEffects.fxFlowSuppressed = true;

        try {
            return MsdfQuads.drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            MsdfEffects.fxFlowSuppressed = false;
        }
    }

    public static boolean drawPlain(
            GuiGraphicsExtractor graphics, String text, float x, float baselineY, float size, int color) {
        MsdfEffects.fxSuppressed = true;

        try {
            return MsdfQuads.drawInternal(
                    graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, MsdfEffects.fxTime, 300.0F);
        } finally {
            MsdfEffects.fxSuppressed = false;
        }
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
        return MsdfQuads.drawInternal(
                graphics, text, x, baselineY, size, color, flowAmount, marqueeAmount, rimAmount, flowTime, flowScale);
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
                    any |= MsdfQuads.drawRun(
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
}
