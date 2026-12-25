package one.ruri.superflight.client.hud.text;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Stage-effect MSDF text rendering and captured stage glyph metadata. */
public final class MsdfStage {
    static final List<float[]> STAGE_GLYPHS = new ArrayList<>();
    static Identifier STAGE_ATLAS;
    static int STAGE_ATLAS_W;
    static int STAGE_ATLAS_H;

    private MsdfStage() {}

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
        boolean drawn =
                MsdfQuads.drawInternal(graphics, text, x, baselineY, size, color, 0.0F, 0.0F, 0.0F, flowTime, 300.0F);
        MsdfEffects.stageFxEnabled = false;
        MsdfEffects.stageFxPad = 0.0F;
        return drawn;
    }
}
