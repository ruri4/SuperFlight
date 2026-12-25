package one.ruri.superflight.client.ui.draw;

import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

/** Texture constants and image blit helpers for panel chrome. */
public final class PanelImages {
    public static final Identifier LOGO = Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_logo.png");
    private static final Identifier LOGO_DARK =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_logo_dark.png");
    public static final Identifier WATERMARK =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_watermark.png");
    public static final Identifier SHADOW =
            Identifier.fromNamespaceAndPath("superflight", "textures/gui/panel_shadow.png");
    public static final int LOGO_TEX_W = 512;
    public static final int LOGO_TEX_H = 256;
    public static final float LOGO_W = 69.3F;
    public static final float LOGO_H = 40.0F;
    public static final int LOGO_PX_W = 277;
    public static final int LOGO_PX_H = 160;
    public static final int WATERMARK_TEX_W = 2048;
    public static final int WATERMARK_TEX_H = 1024;
    public static final int WATERMARK_PX_W = 1440;
    public static final int WATERMARK_PX_H = 786;
    public static final int SHADOW_TEX_W = 1024;
    public static final int SHADOW_TEX_H = 1024;
    public static final int SHADOW_PX_W = 800;
    public static final int SHADOW_PX_H = 473;

    private PanelImages() {}

    public static void blit(
            Identifier texture,
            float x,
            float y,
            float width,
            float height,
            int pixelsWide,
            int pixelsHigh,
            int textureWidth,
            int textureHeight) {
        PanelDraw.graphics.pose().pushMatrix();
        PanelDraw.graphics.pose().translate(PanelDraw.sx(x), PanelDraw.sy(y));
        PanelDraw.graphics.pose().scale(PanelDraw.sl(width) / pixelsWide, PanelDraw.sl(height) / pixelsHigh);
        int tint = net.minecraft.util.ARGB.colorFromFloat(Math.clamp(PanelDraw.alphaMul, 0.0F, 1.0F), 1.0F, 1.0F, 1.0F);
        PanelDraw.graphics.blit(
                GuiPipeline.TEXTURED,
                texture,
                0,
                0,
                0.0F,
                0.0F,
                pixelsWide,
                pixelsHigh,
                textureWidth,
                textureHeight,
                tint);
        PanelDraw.graphics.pose().popMatrix();
    }

    public static void panelShadow() {
        if (!PanelPalette.vanilla) {
            blit(SHADOW, -40.0F, -40.0F, 800.0F, 473.0F, 800, 473, 1024, 1024);
        }
    }

    public static void logo() {
        if (!PanelPalette.vanilla) {
            blit(PanelPalette.dark ? LOGO_DARK : LOGO, 12.0F, 3.0F, 69.3F, 40.0F, 277, 160, 512, 256);
        }
    }

    public static void watermark() {
        if (!PanelPalette.vanilla) {
            blit(WATERMARK, 0.0F, 0.0F, 720.0F, 393.0F, 1440, 786, 2048, 1024);
        }
    }
}
