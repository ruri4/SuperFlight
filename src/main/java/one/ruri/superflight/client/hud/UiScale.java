package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2f;

public final class UiScale {
    static final int HUD_STAGE_W = 854;
    static final int HUD_STAGE_H = 480;
    private static final float STAGE_W = 960.0F;
    private static final float STAGE_H = 540.0F;

    private UiScale() {}

    public static float panel(int guiWidth, int guiHeight) {
        float fit = Math.min(guiWidth / 960.0F, guiHeight / 540.0F);
        return Math.max(0.35F, Math.min(1.6F, fit));
    }

    public static float hud(int guiWidth, int guiHeight) {
        float fit = Math.min(guiWidth / 854.0F, guiHeight / 480.0F);
        return Math.max(0.25F, Math.min(8.0F, fit));
    }

    public static void pushHud(GuiGraphicsExtractor graphics, int guiWidth, int guiHeight) {
        float scale = hud(guiWidth, guiHeight);
        float originX = (guiWidth - 854.0F * scale) * 0.5F;
        float originY = guiHeight - 480.0F * scale;
        graphics.pose().pushMatrix();
        graphics.pose().translate(originX, originY);
        graphics.pose().scale(scale, scale);
    }

    public static void popHud(GuiGraphicsExtractor graphics) {
        graphics.pose().popMatrix();
    }

    public static float poseScale(GuiGraphicsExtractor graphics) {
        Matrix3x2f m = graphics.pose();
        float sx = (float) Math.sqrt(m.m00() * m.m00() + m.m01() * m.m01());
        float sy = (float) Math.sqrt(m.m10() * m.m10() + m.m11() * m.m11());
        return Math.max(1.0E-4F, (sx + sy) * 0.5F);
    }

    public static float poseX(GuiGraphicsExtractor graphics, float x, float y) {
        Matrix3x2f m = graphics.pose();
        return m.m00() * x + m.m10() * y + m.m20();
    }

    public static float poseY(GuiGraphicsExtractor graphics, float x, float y) {
        Matrix3x2f m = graphics.pose();
        return m.m01() * x + m.m11() * y + m.m21();
    }
}
