package one.ruri.superflight.client.hud.frame;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import one.ruri.superflight.client.hud.HudFx;
import one.ruri.superflight.client.hud.HudPop;

/** Draws the readouts in behind the centre circle, then shrinks the circle away. Appearing plays it in reverse. */
public final class HudGather {
    /** Share of the transition spent on the circle alone. */
    private static final float CIRCLE_SHARE = 0.4F;
    /** The last stretch of the way in, where a readout also fades. */
    private static final float FADE_STRETCH = 0.3F;

    private static final float TUCKED_SCALE = 0.05F;
    private static final int FAR = 4000;

    private static float circleOut = 1.0F;
    private static float readoutsOut = 1.0F;
    private static float circleX;
    private static float circleY;
    private static float circleRadius;
    private static boolean clipped;

    /** Where a part sits relative to the circle. OPEN parts are drawn in without being cut off at its edge. */
    public enum Side {
        CIRCLE,
        LEFT,
        RIGHT,
        ABOVE,
        BELOW,
        OPEN
    }

    private HudGather() {}

    public static void frame(float presence, float x, float y, float radius) {
        circleOut = Math.min(1.0F, presence / CIRCLE_SHARE);
        readoutsOut = Math.max(0.0F, (presence - CIRCLE_SHARE) / (1.0F - CIRCLE_SHARE));
        circleX = x;
        circleY = y;
        circleRadius = radius;
    }

    public static void begin(GuiGraphicsExtractor graphics, Side side) {
        if (side == Side.CIRCLE) {
            HudPop.begin(graphics, circleOut, circleX, circleY);
            return;
        }

        graphics.pose().pushMatrix();
        clipped = readoutsOut < 1.0F && side != Side.OPEN;
        if (clipped) {
            // Clipped before scaling, so the cut stays on the circle's edge.
            clipToSide(graphics, side);
        }

        float in = 1.0F - readoutsOut;
        HudPop.scaleAround(graphics, 1.0F - (1.0F - TUCKED_SCALE) * in * in, circleX, circleY);
        HudFx.setFade(Math.min(1.0F, readoutsOut / FADE_STRETCH));
    }

    public static void end(GuiGraphicsExtractor graphics) {
        if (clipped) {
            graphics.disableScissor();
            clipped = false;
        }

        HudPop.end(graphics);
    }

    private static void clipToSide(GuiGraphicsExtractor graphics, Side side) {
        int left = side == Side.RIGHT ? Math.round(circleX + circleRadius) : -FAR;
        int right = side == Side.LEFT ? Math.round(circleX - circleRadius) : FAR;
        int top = side == Side.BELOW ? Math.round(circleY + circleRadius) : -FAR;
        int bottom = side == Side.ABOVE ? Math.round(circleY - circleRadius) : FAR;
        graphics.enableScissor(left, top, right, bottom);
    }
}
