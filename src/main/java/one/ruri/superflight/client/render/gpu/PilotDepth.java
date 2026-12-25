package one.ruri.superflight.client.render.gpu;

import net.minecraft.client.Minecraft;

/** Tracks the captured pilot body depth dimensions and readiness state. */
public final class PilotDepth {
    public static int bodyDepthScreenW = 1;
    public static int bodyDepthScreenH = 1;
    public static boolean pilotDepthReady;

    private PilotDepth() {}

    public static void capturePilotDepth(Minecraft mc, float partial) {
        if (mc != null && mc.getWindow() != null) {
            bodyDepthScreenW = Math.max(1, mc.getWindow().getWidth());
            bodyDepthScreenH = Math.max(1, mc.getWindow().getHeight());
            pilotDepthReady = true;
        }
    }

    public static int pilotDepthWidth() {
        return bodyDepthScreenW;
    }

    public static int pilotDepthHeight() {
        return bodyDepthScreenH;
    }

    public static int peekPilotDepth() {
        return -1;
    }

    public static int takePilotDepth() {
        pilotDepthReady = false;
        return -1;
    }
}
