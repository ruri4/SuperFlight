package one.ruri.superflight.client.camera;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.FlightFeel;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.RenderAttitude;
import one.ruri.superflight.client.render.EffectClock;
import one.ruri.superflight.client.render.FlightShake;

public class CameraHandler {
    private static double phaseYawA;
    private static double phaseYawB;
    private static double phaseYawC;
    private static double phasePitchA;
    private static double phasePitchB;
    private static double phasePitchC;
    private static double phaseRoll;
    private static double phaseDrift;
    private static float lastYaw;
    private static float lastPitch;
    private static float lastRoll;

    public static float lastYaw() {
        return lastYaw;
    }

    public static float lastPitch() {
        return lastPitch;
    }

    public static float lastRoll() {
        return lastRoll;
    }

    public static void computeCameraAngles(Camera camera, float partialTick, float yaw, float pitch, float roll) {
        Minecraft flightMc = Minecraft.getInstance();
        if (RealisticFlight.isRealisticFlying(flightMc.player)) {
            float partial = partialTick;
            float[] smoothed = RenderAttitude.smoothedCameraAngles();
            boolean frontView = CameraController.getMode() == 0
                    && flightMc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
            float[] applied = frontView ? RenderAttitude.frontCameraAngles() : smoothed;
            yaw = applied[0];
            pitch = applied[1];
            roll = RealisticFlight.isRollDisabled() ? 0.0F : applied[2] * RenderAttitude.cameraRollGain();
            if (FreeLook.isOrbitActive() && flightMc.player != null) {
                Vec3 orbitPos = camera.position();
                Vec3 orbitEye = flightMc.player.getEyePosition(partial);
                Vec3 orbitDir = orbitEye.subtract(orbitPos);
                if (orbitDir.lengthSqr() > 0.01) {
                    orbitDir = orbitDir.normalize();
                    float orbitYaw = (float) Math.toDegrees(Math.atan2(-orbitDir.x, orbitDir.z));
                    float orbitPitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, orbitDir.y))));
                    yaw = orbitYaw;
                    pitch = orbitPitch;
                    roll = 0.0F;
                }
            }

            if (CameraController.isFlybyActive() && flightMc.player != null) {
                Vec3 cameraPos = camera.position();
                Vec3 eye = flightMc.player.getEyePosition(partial);
                Vec3 dir = eye.subtract(cameraPos);
                if (dir.lengthSqr() > 0.01) {
                    dir = dir.normalize();
                    float flybyYaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
                    float flybyPitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, dir.y))));
                    yaw = flybyYaw;
                    pitch = flybyPitch;
                    roll = 0.0F;
                }
            }

            RenderAttitude.noteViewRoll(roll);
        } else {
            float flightRoll = FlightFeel.getCameraRoll(partialTick);
            if (Math.abs(flightRoll) > 0.01F) {
                roll += flightRoll;
            }
        }

        float ignitionPunch = Math.min(6.0F, FlightShake.getShakePunch());
        float boomPunch = Math.min(6.0F, FlightShake.getCrossingPunch());
        float amplitude;
        if (RealisticFlight.isRealisticFlying(Minecraft.getInstance().player)) {
            amplitude = Math.min(6.0F, ignitionPunch * 0.85F + boomPunch * 2.0F);
        } else {
            amplitude = Math.min(6.0F, ignitionPunch + boomPunch);
        }

        if (CameraController.isFlybyActive() && flightMc.player != null) {
            double flybyDistance = camera.position().distanceTo(flightMc.player.getEyePosition(partialTick));
            double flybyDamp = Math.max(0.12, Math.min(1.0, 9.0 / Math.max(1.0, flybyDistance)));
            amplitude *= (float) (0.6 * flybyDamp);
        }

        float odBuzz = FlightShake.getOverdriveBuzz();
        if (odBuzz > 0.0F) {
            double odTime = EffectClock.nanos() / 1.0E9;
            float odYaw = (float) (Math.sin(odTime * 333.0) * 0.55 + Math.sin(odTime * 445.0) * 0.3) * odBuzz;
            float odPitch = (float) (Math.cos(odTime * 297.0) * 0.45 + Math.cos(odTime * 419.0) * 0.25) * odBuzz;
            yaw += odYaw;
            pitch += odPitch;
        }

        float odRelease = FlightShake.getOdReleaseShake();
        if (odRelease > 0.0F) {
            double releaseTime = EffectClock.nanos() / 1.0E9;
            float releaseYaw =
                    (float) (Math.sin(releaseTime * 611.0) * 0.6 + Math.sin(releaseTime * 887.0) * 0.4) * odRelease;
            float releasePitch =
                    (float) (Math.cos(releaseTime * 573.0) * 0.55 + Math.cos(releaseTime * 941.0) * 0.45) * odRelease;
            yaw += releaseYaw;
            pitch += releasePitch;
        }

        lastYaw = yaw;
        lastPitch = pitch;
        lastRoll = roll;
        if (!(amplitude <= 0.02F)) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                double speed = mc.isPaused() ? 0.0 : 1.35;
                phaseYawA += 12.7 * speed;
                phaseYawB += 21.3 * speed;
                phaseYawC += 33.1 * speed;
                phasePitchA += 15.1 * speed;
                phasePitchB += 24.7 * speed;
                phasePitchC += 35.9 * speed;
                phaseRoll += 18.2 * speed;
                phaseDrift += mc.isPaused() ? 0.0 : 0.05;
                double buzzYaw = Math.sin(phaseYawA) * 0.55 + Math.sin(phaseYawB) * 0.3 + Math.sin(phaseYawC) * 0.15;
                double buzzPitch =
                        Math.cos(phasePitchA) * 0.55 + Math.cos(phasePitchB) * 0.3 + Math.sin(phasePitchC) * 0.15;
                double buzzRoll = Math.sin(phaseRoll) * 0.45;
                double drift = Math.sin(phaseDrift) * 0.12;
                yaw += (float) ((buzzYaw + drift) * amplitude);
                pitch += (float) ((buzzPitch + drift) * amplitude);
                roll += (float) (buzzRoll * amplitude * 0.5);
                lastYaw = yaw;
                lastPitch = pitch;
                lastRoll = roll;
            }
        }
    }
}
