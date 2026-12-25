package one.ruri.superflight.client.flight.attitude;

import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.FlightTuning;
import one.ruri.superflight.client.flight.input.FlightBinds;
import one.ruri.superflight.client.flight.route.Autopilot;
import one.ruri.superflight.client.flight.route.BorderDash;
import one.ruri.superflight.config.client.ManeuverSettings;
import one.ruri.superflight.engine.flight.StickResponse;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Tracks aircraft attitude quaternions, stick deflection, and camera Euler angles. */
public final class FlightAttitude {
    static final Quaternionf ATTITUDE = new Quaternionf();
    static final Quaternionf PREV_ATTITUDE = new Quaternionf();
    private static final Quaternionf HOLD_ATTITUDE = new Quaternionf();
    private static float stickPitch;
    private static float stickRoll;
    static float camYawDeg;
    static float camPitchDeg;
    static float camRollDeg;

    private static boolean hasPlayerAngles;
    private static float prevTickYaw;
    private static float prevTickPitch;

    static float renderYawDeg;
    static float renderPitchDeg;
    static float renderRollDeg;
    static float prevYawDeg;
    static float prevPitchDeg;
    static float prevRollDeg;

    private FlightAttitude() {}

    static void beginFromPlayer(LocalPlayer player) {
        ATTITUDE.rotationYXZ((float) Math.toRadians(-player.getYRot()), (float) Math.toRadians(player.getXRot()), 0.0F);
        FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
        stickPitch = 0.0F;
        stickRoll = 0.0F;
        camYawDeg = player.getYRot();
        camPitchDeg = player.getXRot();
        camRollDeg = 0.0F;
        renderYawDeg = camYawDeg;
        renderPitchDeg = camPitchDeg;
        renderRollDeg = 0.0F;
        prevYawDeg = camYawDeg;
        prevPitchDeg = camPitchDeg;
        prevRollDeg = camRollDeg;
        PREV_ATTITUDE.set(ATTITUDE);
        RenderAttitude.poleInitialised = false;
        RenderAttitude.frontPoleInitialised = false;

        hasPlayerAngles = false;
        RealisticFlight.handFlipHideTicks = 0;
        RenderAttitude.renderAttitudeInit = false;
        RenderAttitude.lastCameraFrameNanos = 0L;
        FlightMotion.lastGuardX = 0.0 / 0.0;
    }

    static void tickAttitude(LocalPlayer player) {
        float yawInput = FlightBinds.takeYaw();
        float dx = FlightBinds.takeRoll();
        float dy = FlightBinds.takePitch();
        boolean warpLock = BorderDash.isLocked();
        boolean apLock = !warpLock && Autopilot.isActive();
        if (warpLock || apLock) {
            yawInput = 0.0F;
            dx = 0.0F;
            dy = 0.0F;
            if (warpLock) {
                FlightProbes.OMEGA.set(0.0F, 0.0F, 0.0F);
            } else {
                FlightProbes.OMEGA.mul(0.35F);
            }
        }

        StickResponse.Deflection target = StickResponse.target(dx, dy, FlightTuning.stickShape());
        float stickAttack = ManeuverSettings.MANEUVER_STICK_ATTACK.get().floatValue();
        float stickRelease = ManeuverSettings.MANEUVER_STICK_RELEASE.get().floatValue();
        stickRoll = StickResponse.follow(stickRoll, target.roll(), stickAttack, stickRelease);
        stickPitch = StickResponse.follow(stickPitch, target.pitch(), stickAttack, stickRelease);
        FlightProbes.probeYawInput = yawInput;
        float maxPitchRate = ManeuverSettings.MANEUVER_PITCH_RATE.get().floatValue();
        float maxYawRate = ManeuverSettings.MANEUVER_YAW_RATE.get().floatValue();
        float maxRollRate = ManeuverSettings.MANEUVER_ROLL_RATE.get().floatValue();
        float targetPitch = stickPitch * maxPitchRate;
        float targetYaw = yawInput * maxYawRate;
        float targetRoll = stickRoll * maxRollRate;
        float rateResponse = ManeuverSettings.MANEUVER_RATE_RESPONSE.get().floatValue();
        float rateDamping = ManeuverSettings.MANEUVER_RATE_DAMPING.get().floatValue();
        FlightProbes.OMEGA.x = StickResponse.rate(FlightProbes.OMEGA.x, targetPitch, rateResponse, rateDamping);
        FlightProbes.OMEGA.y = StickResponse.rate(FlightProbes.OMEGA.y, targetYaw, rateResponse, rateDamping);
        FlightProbes.OMEGA.z = StickResponse.rate(FlightProbes.OMEGA.z, targetRoll, rateResponse, rateDamping);
        Quaternionf delta =
                new Quaternionf().rotationXYZ(FlightProbes.OMEGA.x, FlightProbes.OMEGA.y, FlightProbes.OMEGA.z);
        ATTITUDE.mul(delta).normalize();
        if (warpLock) {
            ATTITUDE.rotationYXZ((float) Math.toRadians(-BorderDash.lockedYaw()), 0.0F, 0.0F);
        } else if (apLock) {
            HOLD_ATTITUDE.rotationYXZ((float) Math.toRadians(-Autopilot.targetYaw()), 0.0F, 0.0F);
            ATTITUDE.slerp(HOLD_ATTITUDE, 0.35F).normalize();
        }

        Vector3f forward = ATTITUDE.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
        Vector3f right = ATTITUDE.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        Vector3f up = ATTITUDE.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        float rawYaw = wrapDegrees((float) Math.toDegrees(Math.atan2(forward.x, -forward.z)) - 180.0F);
        float rawPitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0F, Math.min(1.0F, forward.y))));
        float rawRoll = (float) Math.toDegrees(Math.atan2(right.y, up.y));
        camYawDeg = rawYaw;
        camPitchDeg = rawPitch;
        camRollDeg = rawRoll;
        float newPitch = Math.max(-89.9F, Math.min(89.9F, rawPitch));
        if (!hasPlayerAngles) {
            prevTickYaw = rawYaw;
            prevTickPitch = newPitch;
        }

        hasPlayerAngles = true;
        player.setYRot(rawYaw);
        player.setXRot(newPitch);
        player.yRotO = prevTickYaw;
        player.xRotO = prevTickPitch;
        prevTickYaw = rawYaw;
        prevTickPitch = newPitch;
    }

    public static float getCamYaw(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        return prevYawDeg + wrapDegrees(camYawDeg - prevYawDeg) * t;
    }

    public static float getCamPitch(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        return prevPitchDeg + (camPitchDeg - prevPitchDeg) * t;
    }

    public static float getCamRoll() {
        return camRollDeg;
    }

    public static float getCamRoll(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        float delta = wrapDegrees(camRollDeg - prevRollDeg);
        return prevRollDeg + delta * t;
    }

    public static float getStickPitch() {
        return stickPitch;
    }

    public static float getStickRoll() {
        return stickRoll;
    }

    static float wrapDegrees(float angle) {
        while (angle > 180.0F) {
            angle -= 360.0F;
        }

        while (angle < -180.0F) {
            angle += 360.0F;
        }

        return angle;
    }
}
