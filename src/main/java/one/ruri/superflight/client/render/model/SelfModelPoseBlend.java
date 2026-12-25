package one.ruri.superflight.client.render.model;

import java.util.Locale;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.attitude.FlightAxes;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import org.joml.Quaternionf;
import org.slf4j.Logger;

public final class SelfModelPoseBlend {
    private static final Logger LOG = ModLog.forClass(SelfModelPoseBlend.class);
    static float flightPoseRamp;
    static final Quaternionf lastFlightQuat = new Quaternionf();
    static boolean hasLastFlightQuat;
    static long flightPoseHoldUntil;

    private static boolean poseBlending;

    private static long poseBlendLastFrameNanos;
    private static boolean poseBlendLiveActive;
    private static int poseBlendLiveFrames;

    private SelfModelPoseBlend() {}

    public static float poseBlendProgress() {
        return flightPoseRamp;
    }

    public static boolean isPoseBlending() {
        return poseBlending;
    }

    static void reset() {
        flightPoseRamp = 0.0F;
        hasLastFlightQuat = false;
        flightPoseHoldUntil = 0L;
        poseBlending = false;
    }

    private static void logBlendLive(boolean active, float target, float dt, float durationSeconds) {
        if (!active) {
            if (poseBlendLiveActive) {
                poseBlendLiveActive = false;
                poseBlendLiveFrames = 0;
                LOG.debug("pose_anim end ramp={}", String.format(Locale.ROOT, "%.2f", flightPoseRamp));
            }
        } else {
            if (!poseBlendLiveActive) {
                poseBlendLiveActive = true;
                poseBlendLiveFrames = 0;
                LOG.debug("pose_anim start target={} duration={}s dt={}ms", new Object[] {
                    String.format(Locale.ROOT, "%.2f", target),
                    String.format(Locale.ROOT, "%.2f", durationSeconds),
                    Math.round(dt * 1000.0F)
                });
            }

            if (flightPoseRamp >= 0.999F) {
                poseBlendLiveFrames = 0;
            } else {
                if (++poseBlendLiveFrames % 10 == 0) {
                    LOG.debug("pose_anim f={} target={} ramp={}", new Object[] {
                        poseBlendLiveFrames,
                        String.format(Locale.ROOT, "%.2f", target),
                        String.format(Locale.ROOT, "%.2f", flightPoseRamp)
                    });
                }
            }
        }
    }

    private static void advancePoseRamp() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null) {
            long now = System.nanoTime();
            float dt = poseBlendLastFrameNanos == 0L
                    ? 0.016F
                    : Math.min(0.12F, Math.max(0.001F, (float) (now - poseBlendLastFrameNanos) / 1.0E9F));
            poseBlendLastFrameNanos = now;
            boolean realistic = RealisticFlight.isRealisticFlying(player);
            if (realistic) {
                Quaternionf attitude = FlightAxes.getRenderModelRotation();
                if (attitude != null) {
                    lastFlightQuat.set(attitude);
                    hasLastFlightQuat = true;
                }
            }

            float target = realistic ? 1.0F : 0.0F;
            boolean blendingIn = target > flightPoseRamp;
            float blendSeconds = blendingIn ? 0.28F : 0.36F;
            float step = dt / blendSeconds;
            flightPoseRamp =
                    blendingIn ? Math.min(target, flightPoseRamp + step) : Math.max(target, flightPoseRamp - step);
            if (flightPoseRamp < 0.002F) {
                flightPoseRamp = 0.0F;
            }

            if (flightPoseRamp == 0.0F && !realistic) {
                hasLastFlightQuat = false;
            }

            poseBlending = flightPoseRamp > 0.002F && (realistic || hasLastFlightQuat);
            logBlendLive(poseBlending, target, dt, blendSeconds);
        }
    }

    public static void onRenderFramePost(DeltaTracker deltaTracker) {
        advancePoseRamp();
    }
}
