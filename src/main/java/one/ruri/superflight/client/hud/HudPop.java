package one.ruri.superflight.client.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shrinks what is drawn into a centre point while it fades out, and grows it back as it fades in. */
public final class HudPop {
    private static final float CLOSED_SCALE = 0.2F;

    private HudPop() {}

    public static void begin(GuiGraphicsExtractor graphics, float presence, float centreX, float centreY) {
        graphics.pose().pushMatrix();
        pull(graphics, presence, centreX, centreY);
        HudFx.setFade(fade(presence));
    }

    public static void end(GuiGraphicsExtractor graphics) {
        HudFx.setFade(1.0F);
        graphics.pose().popMatrix();
    }

    /** Eased so the pull speeds up towards the centre and the way out settles gently. */
    public static void pull(GuiGraphicsExtractor graphics, float presence, float centreX, float centreY) {
        if (presence >= 1.0F) {
            return;
        }

        float closed = 1.0F - presence;
        scaleAround(graphics, 1.0F - (1.0F - CLOSED_SCALE) * closed * closed, centreX, centreY);
    }

    public static void scaleAround(GuiGraphicsExtractor graphics, float scale, float centreX, float centreY) {
        graphics.pose().translate(centreX, centreY);
        graphics.pose().scale(scale, scale);
        graphics.pose().translate(-centreX, -centreY);
    }

    public static float fade(float presence) {
        return presence * presence * (3.0F - 2.0F * presence);
    }
}
