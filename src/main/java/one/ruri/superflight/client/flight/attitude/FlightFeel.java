package one.ruri.superflight.client.flight.attitude;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.config.client.GeneralSettings;

public final class FlightFeel {

    private static double pendingPitch;
    private static double pendingYaw;
    private static double appliedPitchRate;
    private static double appliedYawRate;
    private static float roll;
    private static float rollTarget;
    private static float prevRoll;
    public static volatile double probeLastYawStep;
    public static volatile double probeLastPitchStep;
    public static volatile double probeLastRollStep;
    public static volatile double probeYawRate;
    public static volatile double probePitchRate;

    private static boolean maneuverMode() {
        return GeneralSettings.FLIGHT_CONTROL_MODE.get() == GeneralSettings.FlightControlMode.REALISTIC;
    }

    public static String modeName() {
        return maneuverMode() ? "MANEUVER" : "AIM";
    }

    public static boolean captureTurn(Entity entity, double yawDelta, double pitchDelta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || entity != player) {
            return false;
        } else if (!maneuverMode() && feelEnabled(player)) {
            pendingYaw = pendingYaw + yawDelta * 0.15 * aimSensitivity();
            pendingPitch = pendingPitch + pitchDelta * 0.15 * aimSensitivity();
            return true;
        } else {
            pendingPitch = 0.0;
            pendingYaw = 0.0;
            return false;
        }
    }

    private static boolean feelEnabled(LocalPlayer player) {
        if (!GeneralSettings.ENABLE_FLIGHT_FEEL.get()) {
            return false;
        } else {
            return !ElytraPhysics.wearingUnit(player) ? false : player.isFallFlying();
        }
    }

    public static boolean isManeuverFlying(Entity entity) {
        return maneuverMode() && entity instanceof LocalPlayer player && feelEnabled(player);
    }

    public static boolean isAimMode() {
        return !maneuverMode();
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            reset();
        } else {
            prevRoll = roll;
            if (!feelEnabled(player)) {
                pendingPitch = 0.0;
                pendingYaw = 0.0;
                appliedPitchRate *= 0.6;
                appliedYawRate *= 0.6;
                rollTarget *= 0.85F;
                roll *= 0.85F;
                probeLastYawStep = 0.0;
                probeLastPitchStep = 0.0;
                probeLastRollStep = 0.0;
            } else {
                if (!maneuverMode()) {
                    tickAimIdle();
                }

                probeYawRate = appliedYawRate;
                probePitchRate = appliedPitchRate;
            }
        }
    }

    public static void onRenderFramePre(DeltaTracker deltaTracker) {
        if (pendingYaw != 0.0 || pendingPitch != 0.0) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && !maneuverMode() && feelEnabled(player)) {
                applyAimStep(player);
            } else {
                pendingYaw = 0.0;
                pendingPitch = 0.0;
            }
        }
    }

    private static void applyAimStep(LocalPlayer player) {
        float yawStep = (float) pendingYaw;
        float pitchStep = (float) pendingPitch;
        pendingYaw = 0.0;
        pendingPitch = 0.0;
        float newPitch = Math.max(-85.0F, Math.min(85.0F, player.getXRot() + pitchStep));
        pitchStep = newPitch - player.getXRot();
        player.setYRot(player.getYRot() + yawStep);
        player.setXRot(newPitch);
        player.yRotO += yawStep;
        player.xRotO += pitchStep;
        player.yHeadRot += yawStep;
        player.yHeadRotO += yawStep;
        probeLastYawStep = yawStep;
        probeLastPitchStep = pitchStep;
        probeLastRollStep = 0.0;
        appliedYawRate = 0.0;
        appliedPitchRate = 0.0;
    }

    private static void tickAimIdle() {
        rollTarget *= 0.7F;
        roll *= 0.7F;
    }

    private static double aimSensitivity() {
        return GeneralSettings.AIM_TURN_SENSITIVITY.get();
    }

    public static float getCameraRoll() {
        return roll;
    }

    public static float getCameraRoll(float partialTicks) {
        return !CameraController.cameraOverridesEnabled()
                ? 0.0F
                : prevRoll + (roll - prevRoll) * Math.max(0.0F, Math.min(1.0F, partialTicks));
    }

    public static boolean isRolling() {
        return CameraController.cameraOverridesEnabled() && Math.abs(roll) > 0.01F;
    }

    public static double probeRoll() {
        return roll;
    }

    public static double probeRollTarget() {
        return rollTarget;
    }

    public static int probeMode() {
        return maneuverMode() ? 2 : 0;
    }

    private static void reset() {
        pendingPitch = 0.0;
        pendingYaw = 0.0;
        appliedPitchRate = 0.0;
        appliedYawRate = 0.0;
        roll = 0.0F;
        rollTarget = 0.0F;
        prevRoll = 0.0F;
        probeLastYawStep = 0.0;
        probeLastPitchStep = 0.0;
        probeLastRollStep = 0.0;
    }
}
