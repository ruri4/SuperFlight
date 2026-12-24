package one.ruri.superflight.client.flight;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.config.client.ManeuverSettings;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Maintains the smoothed render attitude and continuous camera Euler angles. */
public final class RenderAttitude {
    private static float lastCameraRollDeg;
    private static float previousPolePitch;
    static boolean poleInitialised;
    private static float frontPreviousPolePitch;
    static boolean frontPoleInitialised;
    static final Quaternionf RENDER_ATTITUDE = new Quaternionf();
    static boolean renderAttitudeInit;
    private static boolean renderAttitudeAdvanced;
    static long lastCameraFrameNanos;
    private static float lastViewRollDeg;

    private RenderAttitude() {}

    public static Quaternionf getRenderAttitude() {
        return new Quaternionf(RENDER_ATTITUDE);
    }

    public static void ensureRenderAttitude() {
        if (!renderAttitudeAdvanced) {
            renderAttitudeAdvanced = true;
            advanceRenderAttitude();
        }
    }

    private static void advanceRenderAttitude() {
        long now = System.nanoTime();
        float dt = lastCameraFrameNanos == 0L ? 0.016F : (float) (now - lastCameraFrameNanos) / 1.0E9F;
        lastCameraFrameNanos = now;
        dt = Math.max(0.001F, Math.min(0.1F, dt));
        float smoothing = ManeuverSettings.MANEUVER_CAMERA_SMOOTHING.get().floatValue();
        float alpha = 1.0F - (float) Math.exp(-smoothing * dt);
        float partial = Math.max(
                0.0F, Math.min(1.0F, Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)));
        Quaternionf target = new Quaternionf(RealisticFlight.PREV_ATTITUDE).slerp(RealisticFlight.ATTITUDE, partial);
        if (!renderAttitudeInit) {
            RENDER_ATTITUDE.set(target);
            renderAttitudeInit = true;
        }

        RENDER_ATTITUDE.slerp(target, alpha);
    }

    public static void onRenderFramePre(DeltaTracker deltaTracker) {
        renderAttitudeAdvanced = false;
    }

    public static float[] smoothedCameraAngles() {
        ensureRenderAttitude();
        float[] angles = continuousAngles(RENDER_ATTITUDE, false);
        float yaw = angles[0];
        float pitch = angles[1];
        float roll = angles[2];
        RealisticFlight.renderYawDeg = yaw;
        RealisticFlight.renderPitchDeg = pitch;
        RealisticFlight.renderRollDeg = roll;
        lastCameraRollDeg = roll;
        return new float[] {yaw, pitch, roll};
    }

    public static float[] frontCameraAngles() {
        Quaternionf flipped = new Quaternionf(RENDER_ATTITUDE).mul(new Quaternionf().rotationY(3.1415927F));
        return continuousAngles(flipped, true);
    }

    private static float[] continuousAngles(Quaternionf attitude, boolean front) {
        Vector3f forward = attitude.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
        Vector3f right = attitude.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        Vector3f up = attitude.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        float yaw = RealisticFlight.wrapDegrees((float) Math.toDegrees(Math.atan2(forward.x, -forward.z)) - 180.0F);
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0F, Math.min(1.0F, forward.y))));
        float roll = RealisticFlight.wrapDegrees((float) Math.toDegrees(Math.atan2(right.y, up.y)));
        boolean initialised = front ? frontPoleInitialised : poleInitialised;
        float previous = front ? frontPreviousPolePitch : previousPolePitch;
        float beyond = pitch >= 0.0F ? 180.0F - pitch : -180.0F - pitch;
        if (initialised
                && Math.abs(RealisticFlight.wrapDegrees(beyond - previous))
                        < Math.abs(RealisticFlight.wrapDegrees(pitch - previous))) {
            yaw = RealisticFlight.wrapDegrees(yaw + 180.0F);
            pitch = beyond;
            roll = RealisticFlight.wrapDegrees(roll + 180.0F);
        }

        if (front) {
            frontPreviousPolePitch = pitch;
            frontPoleInitialised = true;
        } else {
            previousPolePitch = pitch;
            poleInitialised = true;
        }

        return new float[] {yaw, pitch, roll};
    }

    public static float getAppliedCameraRoll() {
        return RealisticFlight.isRollDisabled() ? 0.0F : lastCameraRollDeg * cameraRollGain();
    }

    public static void noteViewRoll(float roll) {
        lastViewRollDeg = roll;
    }

    public static float getViewRoll() {
        return lastViewRollDeg;
    }

    public static float getRenderRoll() {
        return lastCameraRollDeg;
    }

    public static float cameraRollGain() {
        return ManeuverSettings.MANEUVER_CAMERA_ROLL_GAIN.get().floatValue();
    }
}
