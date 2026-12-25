package one.ruri.superflight.client.render.meteor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.render.effect.*;
import one.ruri.superflight.config.client.GeneralSettings;
import one.ruri.superflight.config.client.SoundSettings;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

final class OdMeteorMotion {
    private static final Logger LOG = ModLog.forClass(OdMeteorMotion.class);
    private static Vec3 prevAxis;
    private static long prevAxisNanos;
    private static double heldYawRate;
    private static double heldPitchRate;
    private static long lastProbeNanos = 0L;
    private static boolean exitStarted;
    private static long exitStartMillis;
    private static boolean localExitSoundPlayed;

    private OdMeteorMotion() {}

    static Vec3 computeBendAndProbe(
            Minecraft mc,
            LocalPlayer player,
            Vec3 axis,
            Quaternionf localRotation,
            Vector3f camRight,
            Vector3f camUp,
            Vector3f camForward,
            Vec3 localHead,
            Vec3 localCamPos,
            Vec3 localAxis,
            float scale,
            float shaderTime,
            float rampUse,
            double camDistWorld) {
        Vec3 bendLocal = Vec3.ZERO;
        double slipRight = 0.0;
        double slipUp = 0.0;
        double yawRate = 0.0;
        double pitchRate = 0.0;
        if (player != null) {
            Vec3 look = player.getLookAngle();
            Vec3 bodyRight = EffectAnchor.right(player);
            Vec3 bodyUp = EffectAnchor.up(player);
            long now = System.nanoTime();
            if (mc.isPaused()) {
                yawRate = heldYawRate;
                pitchRate = heldPitchRate;
            } else if (prevAxis != null && now - prevAxisNanos > 1000000L && now - prevAxisNanos < 200000000L) {
                double dt = (now - prevAxisNanos) / 1.0E9;
                Vec3 omega = prevAxis.cross(axis).scale(1.0 / dt);
                yawRate = omega.dot(bodyUp);
                pitchRate = omega.dot(bodyRight);
                if (!Double.isFinite(yawRate)) {
                    yawRate = 0.0;
                }

                if (!Double.isFinite(pitchRate)) {
                    pitchRate = 0.0;
                }
            }

            heldYawRate = yawRate;
            heldPitchRate = pitchRate;
            prevAxis = axis;
            prevAxisNanos = now;
            double maxSlant = Math.sin(Math.toRadians(40.0));
            slipRight = Math.max(-maxSlant, Math.min(maxSlant, look.dot(bodyRight)));
            slipUp = Math.max(-maxSlant, Math.min(maxSlant, look.dot(bodyUp)));
            double yawLag = Math.max(-maxSlant, Math.min(maxSlant, yawRate * 0.25));
            double pitchLag = Math.max(-maxSlant, Math.min(maxSlant, pitchRate * 0.25));
            Vec3 bendWorld = bodyRight
                    .scale(-(slipRight * 0.5 + yawLag) * 1.0)
                    .add(bodyUp.scale(-(slipUp * 0.5 + pitchLag) * 1.0));
            if (bendWorld.length() > maxSlant) {
                bendWorld = bendWorld.normalize().scale(maxSlant);
            }

            bendLocal = localRotation != null ? EffectSpace.toLocal(localRotation, bendWorld) : bendWorld;
        } else {
            prevAxis = null;
        }

        if (System.nanoTime() - lastProbeNanos > 1000000000L) {
            lastProbeNanos = System.nanoTime();
            Matrix4f probeProjection = FabricClientBridge.lastProjectionMatrix();
            float tanHalfProbe = 1.0F / Math.max(probeProjection.m11(), 1.0E-4F);
            float aspectNow = (float) Math.max(mc.getWindow().getWidth(), 1)
                    / Math.max(mc.getWindow().getHeight(), 1);
            Vec3 right3 = new Vec3(camRight.x, camRight.y, camRight.z);
            Vec3 up3 = new Vec3(camUp.x, camUp.y, camUp.z);
            Vec3 fwd3 = new Vec3(camForward.x, camForward.y, camForward.z);
            Vec3 rel = localHead.subtract(localCamPos);
            float zc = (float) rel.dot(fwd3);
            float nx = zc > 0.05F ? (float) rel.dot(right3) / (zc * tanHalfProbe * aspectNow) : 0.0F / 0.0F;
            float ny = zc > 0.05F ? (float) rel.dot(up3) / (zc * tanHalfProbe) : 0.0F / 0.0F;
            Vec3 tail = localHead.subtract(localAxis.scale(90.0 * scale));
            Vec3 relT = tail.subtract(localCamPos);
            float zt = (float) relT.dot(fwd3);
            float nxT = zt > 0.05F ? (float) relT.dot(right3) / (zt * tanHalfProbe * aspectNow) : 0.0F / 0.0F;
            float nyT = zt > 0.05F ? (float) relT.dot(up3) / (zt * tanHalfProbe) : 0.0F / 0.0F;
            LOG.debug(
                    "od_meteor probe t={} ramp={} space={} dist={} scale={} fov={} headZ={} headNdc=({},{}) tailZ={} "
                            + "tailNdc=({},{}) bend=({},{})",
                    new Object[] {
                        String.format("%.2f", shaderTime),
                        String.format("%.2f", rampUse),
                        EffectSpace.active(player) ? "model" : "world",
                        String.format("%.1f", camDistWorld),
                        String.format("%.3f", scale),
                        String.format("%.1f", 2.0 * Math.toDegrees(Math.atan(tanHalfProbe))),
                        String.format("%.2f", zc),
                        String.format("%.2f", nx),
                        String.format("%.2f", ny),
                        String.format("%.2f", zt),
                        String.format("%.2f", nxT),
                        String.format("%.2f", nyT),
                        String.format("%.2f", slipRight),
                        String.format("%.2f", slipUp)
                    });
        }

        return bendLocal;
    }

    static float updateExitFlashAge(float odElapsed) {
        if (odElapsed >= 17.85F) {
            long nowMillis = EffectClock.nanos() / 1000000L;
            if (!exitStarted) {
                exitStarted = true;
                exitStartMillis = nowMillis;
            }

            return (float) (nowMillis - exitStartMillis) / 1000.0F;
        } else {
            exitStarted = false;
            return -1.0F;
        }
    }

    static void updateExitSound(Minecraft mc, float flashAge) {
        if (flashAge > 0.0F && !localExitSoundPlayed) {
            localExitSoundPlayed = true;
            playLocalExitBoom(mc);
        } else if (flashAge < 0.0F) {
            localExitSoundPlayed = false;
        }
    }

    private static void playLocalExitBoom(Minecraft mc) {
        if (GeneralSettings.ENABLE_SOUND.get() && mc.getSoundManager() != null) {
            double master = Math.max(0.0, Math.min(4.0, SoundSettings.MASTER_VOLUME.get()));
            double gain = Math.max(0.0, Math.min(4.0, SoundSettings.OD_EXIT_VOLUME.get()));
            EffectEditMode.playSound(
                    mc.getSoundManager(),
                    new SimpleSoundInstance(
                            ModSounds.CUE_OD_EXIT_NEAR.location(),
                            SoundSource.PLAYERS,
                            (float) (1.5 * master * gain),
                            1.0F,
                            RandomSource.create(),
                            false,
                            0,
                            Attenuation.NONE,
                            0.0,
                            0.0,
                            0.0,
                            true));
        }
    }
}
