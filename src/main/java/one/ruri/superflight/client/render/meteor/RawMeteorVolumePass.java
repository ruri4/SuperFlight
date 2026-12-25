package one.ruri.superflight.client.render.meteor;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.contrail.VapourBursts;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.gpu.LevelRenderFrame;
import one.ruri.superflight.config.client.EffectSettings;

final class RawMeteorVolumePass {
    private static final float[] KEY_T = new float[] {0.0F, 0.06F, 0.17F, 0.38F, 0.66F, 1.0F};
    private static final float[] KEY_SIZE = new float[] {0.16F, 0.6F, 1.0F, 0.7F, 0.36F, 0.12F};
    private static final float[] KEY_ALPHA = new float[] {0.0F, 0.66F, 1.0F, 0.55F, 0.2F, 0.0F};
    private static float odDim;

    private RawMeteorVolumePass() {}

    static float sampleCurve(float[] values, float t) {
        if (t <= KEY_T[0]) {
            return values[0];
        }

        for (int i = 1; i < KEY_T.length; i++) {
            if (t <= KEY_T[i]) {
                float span = KEY_T[i] - KEY_T[i - 1];
                float k = span <= 1.0E-5F ? 1.0F : (t - KEY_T[i - 1]) / span;
                return values[i - 1] + (values[i] - values[i - 1]) * k;
            }
        }

        return values[values.length - 1];
    }

    static float updateOdDim(float dt, boolean burning) {
        if (burning) {
            odDim = Math.min(1.0F, odDim + dt / 0.3F);
        } else {
            odDim = odDim + (0.0F - odDim) * Math.min(1.0F, dt * 3.5F);
            if (odDim < 0.004F) {
                odDim = 0.0F;
            }
        }

        return odDim;
    }

    static void tickVapour(boolean paused, float dt) {
        if (!paused && VapourBursts.vapourDelay > 0 && --VapourBursts.vapourDelay == 0) {
            VapourBursts.triggerVapour(
                    VapourBursts.vapourDelayPeak, VapourBursts.vapourDelayDuration, VapourBursts.vapourDelaySize);
        }

        if (VapourBursts.vapourPeak > 0.0F && (VapourBursts.vapourAge += dt) >= VapourBursts.vapourDuration) {
            VapourBursts.vapourAge = 0.0F;
            VapourBursts.vapourPeak = 0.0F;
        }
    }

    static void drawAirflow(
            Minecraft mc,
            LevelRenderFrame frame,
            Vec3 head,
            Vec3 axis,
            float time,
            boolean airflowEdit,
            boolean stage3Flame,
            float fade,
            float handover,
            float scale,
            float stage3Ramp,
            float whiten) {
        boolean flameOn = airflowEdit
                || EffectOffsets.visible("airflow")
                        && (stage3Flame ? EffectSettings.ENABLE_FIRE.get() : EffectSettings.ENABLE_AURA.get());
        if ((fade > 0.01F || handover > 0.01F) && flameOn) {
            float auraScale = stage3Flame ? 1.0F : MeteorShape.auraSize();
            float auraOpacity = stage3Flame ? 1.0F : MeteorShape.auraDensity();
            float airflowLength = 19.0F
                    * scale
                    * auraScale
                    * (1.0F + (MeteorShape.trailLength() - 1.0F) * stage3Ramp)
                    * (1.0F + 0.5F * handover);
            float airflowRadius = 3.2F * scale * auraScale * (1.0F + 0.08F * handover);
            float airflowIntensity = fade * (2.5F + 1.0F * stage3Ramp) * auraOpacity + 1.3F * handover;
            float airflowWhiten = whiten * (1.0F - 0.7F * handover);
            MeteorVolume.airflowTint = handover;
            MeteorVolume.drawVolume(
                    mc,
                    frame,
                    head,
                    axis,
                    time,
                    airflowLength,
                    airflowRadius,
                    48.0F,
                    airflowWhiten,
                    airflowIntensity,
                    0.0F,
                    1.0F,
                    0.0F,
                    0.0F,
                    stage3Ramp * MeteorShape.sphereAmount());
            MeteorVolume.airflowTint = 0.0F;
        }
    }

    static void drawVapour(Minecraft mc, LevelRenderFrame frame, Vec3 head, Vec3 axis, float time) {
        boolean vapourOn = EffectEditMode.isEditing("vapour")
                || EffectOffsets.visible("vapour") && EffectSettings.ENABLE_VAPOUR.get();
        if (VapourBursts.vapourPeak > 0.0F && vapourOn) {
            float t = Math.min(1.0F, VapourBursts.vapourAge / VapourBursts.vapourDuration);
            float curveSize = sampleCurve(KEY_SIZE, t);
            float curveAlpha = sampleCurve(KEY_ALPHA, t);
            float intensity = VapourBursts.vapourPeak * curveAlpha * 0.34F;
            if (intensity > 0.004F) {
                float size = VapourBursts.vapourSize * curveSize;
                MeteorVolume.drawVolume(
                        mc,
                        frame,
                        head.add(VapourBursts.vapourOffset),
                        axis,
                        time,
                        5.4F * size,
                        4.0F * size,
                        1.7F,
                        1.0F,
                        intensity,
                        0.0F,
                        1.15F,
                        2.0F,
                        VapourBursts.vapourSeed,
                        0.0F);
            }
        }
    }
}
