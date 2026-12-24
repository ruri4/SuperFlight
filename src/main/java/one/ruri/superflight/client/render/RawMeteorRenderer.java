package one.ruri.superflight.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Vector3f;

public final class RawMeteorRenderer {
    static boolean failed;
    static float fxRamp;
    private static final int FX_HOLD_FRAMES = 5;
    private static final int HANDOVER_START_TICKS = 297;
    private static float burnoutHandover;
    private static float airflowWhiten = 1.0F;
    private static float stageTanHalf = 0.0F;
    static float stage3Ramp;
    private static final boolean OD_METEOR_ARCHIVED = false;
    private static float odRamp;
    private static float odExit = -1.0F;
    private static float odDim;
    private static float odTimeBase;
    private static boolean odWasBurning;
    private static final float OD_EXIT_SECONDS = 0.55F;
    private static final boolean OD_EXIT_ANIMATION = false;
    private static final float OD_FADE_IN_SECONDS = 0.7F;
    private static final float OD_FADE_OUT_SECONDS = 0.9F;
    private static float fade;
    private static float scale = 1.0F;
    private static float whiten;
    private static Vec3 smoothAxis;
    private static Vec3 lastFlameHead = Vec3.ZERO;
    private static Vec3 lastFlameAxis = new Vec3(0.0, 0.0, 1.0);
    private static final double AXIS_SMOOTHING = 0.45;
    private static final float[] KEY_T = new float[] {0.0F, 0.06F, 0.17F, 0.38F, 0.66F, 1.0F};
    private static final float[] KEY_SIZE = new float[] {0.16F, 0.6F, 1.0F, 0.7F, 0.36F, 0.12F};
    private static final float[] KEY_ALPHA = new float[] {0.0F, 0.66F, 1.0F, 0.55F, 0.2F, 0.0F};
    private static long lastFrameNanos;

    public static boolean odMeteorActive() {
        return odRamp > 0.004F && OdMeteorFx.shown();
    }

    public static Vec3 getFlameHead() {
        return lastFlameHead;
    }

    public static Vec3 getFlameAxis() {
        return lastFlameAxis;
    }

    public static float getStage3Ramp() {
        return stage3Ramp;
    }

    private static float sampleCurve(float[] values, float t) {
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

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        FlightState flight = FlightState.current();
        if (!ControlPanelScreen.isOpen()) {
            {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null) {
                    if (mc.player != null) {
                        stageTanHalf = 1.0F
                                / Math.max(
                                        FabricClientBridge.lastProjectionMatrix()
                                                .m11(),
                                        1.0E-4F);
                        boolean paused = mc.isPaused();
                        long now = EffectClock.nanos();
                        float dt = lastFrameNanos == 0L ? 0.0F : (float) (now - lastFrameNanos) / 1.0E9F;
                        lastFrameNanos = now;
                        dt = Math.min(Math.max(dt, 0.0F), 0.1F);
                        boolean airflowEdit = EffectEditMode.isActive()
                                && EffectEditMode.isEditing("airflow")
                                && EffectEditMode.previewActive();
                        boolean burning = flight.overdrive().burning() || airflowEdit;
                        boolean stage3 = flight.stage() == 3;
                        double speedNow = mc.player.getDeltaMovement().length();
                        float time = (float) (((float) mc.level.getGameTime()
                                        + frame.partialTick().getGameTimeDeltaPartialTick(false))
                                * 0.0166);
                        float whitenTarget = burning ? 0.0F : 1.0F;
                        if (burning) {
                            if (!odWasBurning) {
                                odTimeBase = time;
                            }

                            odExit = -1.0F;
                            odRamp = Math.min(1.0F, odRamp + dt / 0.7F);
                        } else if (odRamp > 0.004F) {
                            odExit = -1.0F;
                            odRamp = Math.max(0.0F, odRamp - dt / 0.6F);
                        } else {
                            odExit = -1.0F;
                            odRamp = Math.max(0.0F, odRamp - dt / 0.9F);
                        }

                        updateOdDim(dt, burning && OdMeteorFx.shown());
                        OdDimFilter.render(mc, odDim * OdDimFilter.brightnessScale(mc));
                        odWasBurning = burning;
                        boolean firstPersonView =
                                mc.options != null && mc.options.getCameraType().isFirstPerson();
                        boolean meteorOn = odMeteorActive() && !firstPersonView;
                        float targetScale;
                        float targetIntensity;
                        if (meteorOn) {
                            targetIntensity = 0.0F;
                            targetScale = 1.0F;
                        } else if (burning) {
                            float mach = (float) (speedNow / 17.15);
                            if (mach <= 2.5F) {
                                float t = Math.min(1.0F, Math.max(0.0F, (mach - 2.0F) / 0.5F));
                                targetIntensity = 0.16F + 0.12F * t;
                                targetScale = 0.55F + 0.14F * t;
                                whitenTarget = 1.0F;
                            } else {
                                float t = Math.min(1.0F, Math.max(0.0F, (mach - 2.5F) / 0.5F));
                                targetIntensity = 0.28F + 0.72F * t;
                                targetScale = 0.69F + 0.31F * t;
                                whitenTarget = 1.0F - t;
                            }
                        } else if (flight.stage() == 2) {
                            float ramp = (float) Math.min(1.0, Math.max(0.0, (speedNow - 17.0) / 2.5));
                            targetIntensity = 0.17F * ramp;
                            targetScale = 0.32F;
                        } else {
                            targetIntensity = 0.0F;
                            targetScale = 0.32F;
                        }

                        float fadeRate = paused ? 0.0F : targetIntensity > fade ? 0.06F : Math.min(1.0F, dt * 0.55F);
                        fade = fade + (targetIntensity - fade) * fadeRate;
                        float scaleRate = paused ? 0.0F : targetScale > scale ? 0.03F : Math.min(1.0F, dt * 0.55F);
                        scale = scale + (targetScale - scale) * scaleRate;
                        whiten = whiten + (whitenTarget - whiten) * (paused ? 0.0F : 0.05F);
                        if (burning) {
                            stage3Ramp = Math.max(0.0F, Math.min(1.0F, fade));
                        } else if ((stage3Ramp = stage3Ramp + (0.0F - stage3Ramp) * Math.min(1.0F, dt * 0.55F))
                                < 0.004F) {
                            stage3Ramp = 0.0F;
                        }

                        if (burning) {
                            fxRamp = Math.max(0.0F, Math.min(1.0F, fade));
                        } else {
                            fxRamp = Math.max(0.0F, fxRamp - dt * 4.5F);
                        }

                        if (!paused && VapourBursts.vapourDelay > 0 && --VapourBursts.vapourDelay == 0) {
                            VapourBursts.triggerVapour(
                                    VapourBursts.vapourDelayPeak,
                                    VapourBursts.vapourDelayDuration,
                                    VapourBursts.vapourDelaySize);
                        }

                        if (VapourBursts.vapourPeak > 0.0F
                                && (VapourBursts.vapourAge += dt) >= VapourBursts.vapourDuration) {
                            VapourBursts.vapourAge = 0.0F;
                            VapourBursts.vapourPeak = 0.0F;
                        }

                        if (airflowEdit) {
                            float pulse = 0.35F
                                    + 0.65F
                                            * (0.5F
                                                    + 0.5F
                                                            * (float) Math.sin(EffectEditMode.previewPhase("airflow")
                                                                    * 3.141592653589793
                                                                    * 2.0));
                            fade = Math.max(fade, 0.25F + 0.75F * pulse);
                            scale = 0.85F;
                            stage3Ramp = 0.6F;
                        }

                        if (!(fade <= 0.01F) || !(VapourBursts.vapourPeak <= 0.0F) || !(odRamp <= 0.004F)) {
                            RenderSystem.assertOnRenderThread();
                            if (!failed) {
                                Vec3 velocity = mc.player.getDeltaMovement();
                                if (!(velocity.length() < 0.5)) {
                                    Vec3 rawAxis = EffectAnchor.axis(mc.player, velocity);
                                    if (EffectAnchor.bodyFrame(mc.player)) {
                                        smoothAxis = rawAxis;
                                    } else if (smoothAxis == null) {
                                        smoothAxis = rawAxis;
                                    } else if (!paused) {
                                        smoothAxis = smoothAxis.scale(0.55).add(rawAxis.scale(0.45));
                                        smoothAxis = smoothAxis.length() < 1.0E-4 ? rawAxis : smoothAxis.normalize();
                                    }

                                    Vec3 axis = smoothAxis;
                                    Vec3 head;
                                    lastFlameHead = head = EffectAnchor.origin(
                                                    mc.player,
                                                    frame.partialTick().getGameTimeDeltaPartialTick(false),
                                                    0.35)
                                            .add(axis.scale(1.2))
                                            .add(EffectOffsets.worldOffset(mc.player, "airflow"));
                                    lastFlameAxis = axis;
                                    boolean stage3Flame = stage3 || airflowEdit;
                                    float handover = 0.0F;
                                    if (burning) {
                                        handover = flight.overdrive().burnTicks() >= 297 ? 1.0F : 0.0F;
                                    } else if (flight.stage() == 2) {
                                        handover = Math.max(0.0F, 1.0F - FlightFov.burnoutFadeProgress());
                                    }

                                    burnoutHandover = handover;
                                    if (meteorOn) {
                                        OdMeteorFx.render(mc, frame, head, axis, time - odTimeBase, odRamp, odExit);
                                    }

                                    boolean flameOn = airflowEdit
                                            || EffectOffsets.visible("airflow")
                                                    && (stage3Flame
                                                            ? MeteorShape.effectEnabled(FxConfig.ENABLE_FIRE, true)
                                                            : MeteorShape.effectEnabled(FxConfig.ENABLE_AURA, true));
                                    if ((fade > 0.01F || burnoutHandover > 0.01F) && flameOn) {
                                        float auraScale = stage3Flame ? 1.0F : MeteorShape.auraSize();
                                        float auraOpacity = stage3Flame ? 1.0F : MeteorShape.auraDensity();
                                        float airflowLength = 19.0F
                                                * scale
                                                * auraScale
                                                * (1.0F + (MeteorShape.trailLength() - 1.0F) * stage3Ramp)
                                                * (1.0F + 0.5F * handover);
                                        float airflowRadius = 3.2F * scale * auraScale * (1.0F + 0.08F * handover);
                                        float airflowIntensity =
                                                fade * (2.5F + 1.0F * stage3Ramp) * auraOpacity + 1.3F * handover;
                                        airflowWhiten = whiten * (1.0F - 0.7F * handover);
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
                                        airflowWhiten = whiten;
                                        MeteorVolume.airflowTint = 0.0F;
                                    }

                                    boolean vapourOn = EffectEditMode.isEditing("vapour")
                                            || EffectOffsets.visible("vapour")
                                                    && MeteorShape.effectEnabled(FxConfig.ENABLE_VAPOUR, true);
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

                                    MeteorAberration.drawAberration(mc);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void updateOdDim(float dt, boolean burning) {
        if (burning) {
            odDim = Math.min(1.0F, odDim + dt / 0.3F);
        } else {
            odDim = odDim + (0.0F - odDim) * Math.min(1.0F, dt * 3.5F);
            if (odDim < 0.004F) {
                odDim = 0.0F;
            }
        }
    }

    public static void stageCameraBasis(Vector3f forward, Vector3f up, Vector3f right) {
        Matrix3f inverseView = RenderHelper.inverseViewRotation();
        forward.set(0.0F, 0.0F, -1.0F);
        up.set(0.0F, 1.0F, 0.0F);
        right.set(1.0F, 0.0F, 0.0F);
        inverseView.transform(forward);
        inverseView.transform(up);
        inverseView.transform(right);
        if (!(forward.lengthSquared() < 1.0E-6F)
                && !(up.lengthSquared() < 1.0E-6F)
                && !(right.lengthSquared() < 1.0E-6F)) {
            forward.normalize();
            up.normalize();
            right.normalize();
        } else {
            forward.set(0.0F, 0.0F, -1.0F);
            up.set(0.0F, 1.0F, 0.0F);
            right.set(1.0F, 0.0F, 0.0F);
        }
    }

    public static float stageTanHalfFov() {
        return stageTanHalf;
    }
}
