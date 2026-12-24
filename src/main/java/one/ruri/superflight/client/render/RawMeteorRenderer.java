package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.FxTheme;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import one.ruri.superflight.network.ContrailNetwork;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public final class RawMeteorRenderer {
    private static final Logger LOG = ModLog.forClass(RawMeteorRenderer.class);
    private static final String METEOR_UBO = "RawMeteorParams";
    private static final BindGroupLayout METEOR_LAYOUT = BindGroupLayout.builder()
            .withUniform(METEOR_UBO, UniformType.UNIFORM_BUFFER)
            .build();
    private static final RenderPipeline METEOR_PIPELINE = MachRender.createFullscreenOverlayPipeline(
            "raw_meteor", "core/mach_raw_meteor", METEOR_LAYOUT, MachRender.BLEND_ONE_ONE);
    private static final String ABERRATION_UBO = "AberrationParams";
    private static final BindGroupLayout ABERRATION_LAYOUT = BindGroupLayout.builder()
            .withUniform(ABERRATION_UBO, UniformType.UNIFORM_BUFFER)
            .build();
    private static final RenderPipeline ABERRATION_PIPELINE = MachRender.createFullscreenPostPipeline(
            "aberration", "post/mach_aberration", ABERRATION_LAYOUT, MachRender.BLEND_OPAQUE);
    private static boolean failed;
    private static float fxRamp;
    private static final int FX_HOLD_FRAMES = 5;
    private static final int HANDOVER_START_TICKS = 297;
    private static float burnoutHandover;
    private static float airflowTint;
    private static float airflowWhiten = 1.0F;
    private static float stageTanHalf = 0.0F;
    private static float stage3Ramp;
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
    private static float vapourPeak;
    private static float vapourSize = 1.0F;
    private static float vapourAge;
    private static float vapourDuration = 0.32F;
    private static float vapourSeed;
    private static int vapourDelay;
    private static float vapourDelayPeak;
    private static float vapourDelayDuration = 0.32F;
    private static float vapourDelaySize = 0.62F;
    private static Vec3 vapourOffset = Vec3.ZERO;
    private static long lastFrameNanos;
    private static final Random RANDOM = new Random();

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

    public static void triggerVapour(float peak, float durationSeconds, float size) {
        vapourPeak = peak;
        vapourDuration = Math.max(0.05F, durationSeconds);
        vapourSize = size;
        vapourAge = 0.0F;
        vapourSeed = RANDOM.nextFloat() * 40.0F;
        vapourOffset = Vec3.ZERO;
        sendVapourToOtherPlayers(peak, durationSeconds, size);
    }

    private static void sendVapourToOtherPlayers(float peak, float durationSeconds, float size) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null
                && mc.level != null
                && mc.getConnection() != null
                && mc.getConnection().getOnlinePlayers().size() > 1) {
            try {
                Vec3 motion = player.getDeltaMovement();
                Vec3 axis = motion.lengthSqr() > 1.0E-4
                        ? motion.normalize()
                        : player.getLookAngle().normalize();
                ClientNetwork.sendToServer(new ContrailNetwork.C2SFxEvent(
                        1,
                        player.getX(),
                        player.getY() + 0.6,
                        player.getZ(),
                        (float) axis.x,
                        (float) axis.y,
                        (float) axis.z,
                        peak,
                        durationSeconds,
                        size));
            } catch (RuntimeException error) {
                LOG.debug("vapour fx broadcast failed: {}", error.toString());
            }
        }
    }

    public static void triggerVapourAround(float peak, float durationSeconds, float size, double radius) {
        triggerVapour(peak, durationSeconds, size);
        vapourOffset = new Vec3(
                (RANDOM.nextDouble() - 0.5) * 2.0 * radius,
                (RANDOM.nextDouble() - 0.5) * 2.0 * radius,
                (RANDOM.nextDouble() - 0.5) * 2.0 * radius);
    }

    public static void triggerVapourDelayed(int ticks, float peak, float durationSeconds, float size) {
        vapourDelay = Math.max(1, ticks);
        vapourDelayPeak = peak;
        vapourDelayDuration = Math.max(0.05F, durationSeconds);
        vapourDelaySize = size;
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

                        if (!paused && vapourDelay > 0 && --vapourDelay == 0) {
                            triggerVapour(vapourDelayPeak, vapourDelayDuration, vapourDelaySize);
                        }

                        if (vapourPeak > 0.0F && (vapourAge += dt) >= vapourDuration) {
                            vapourAge = 0.0F;
                            vapourPeak = 0.0F;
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

                        if (!(fade <= 0.01F) || !(vapourPeak <= 0.0F) || !(odRamp <= 0.004F)) {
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
                                        handover = Math.max(0.0F, 1.0F - ClientFxHandler.burnoutFadeProgress());
                                    }

                                    burnoutHandover = handover;
                                    if (meteorOn) {
                                        OdMeteorFx.render(mc, frame, head, axis, time - odTimeBase, odRamp, odExit);
                                    }

                                    boolean flameOn = airflowEdit
                                            || EffectOffsets.visible("airflow")
                                                    && (stage3Flame
                                                            ? effectEnabled(FxConfig.ENABLE_FIRE, true)
                                                            : effectEnabled(FxConfig.ENABLE_AURA, true));
                                    if ((fade > 0.01F || burnoutHandover > 0.01F) && flameOn) {
                                        float auraScale = stage3Flame ? 1.0F : auraSize();
                                        float auraOpacity = stage3Flame ? 1.0F : auraDensity();
                                        float airflowLength = 19.0F
                                                * scale
                                                * auraScale
                                                * (1.0F + (trailLength() - 1.0F) * stage3Ramp)
                                                * (1.0F + 0.5F * handover);
                                        float airflowRadius = 3.2F * scale * auraScale * (1.0F + 0.08F * handover);
                                        float airflowIntensity =
                                                fade * (2.5F + 1.0F * stage3Ramp) * auraOpacity + 1.3F * handover;
                                        airflowWhiten = whiten * (1.0F - 0.7F * handover);
                                        airflowTint = handover;
                                        drawVolume(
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
                                                stage3Ramp * sphereAmount());
                                        airflowWhiten = whiten;
                                        airflowTint = 0.0F;
                                    }

                                    boolean vapourOn = EffectEditMode.isEditing("vapour")
                                            || EffectOffsets.visible("vapour")
                                                    && effectEnabled(FxConfig.ENABLE_VAPOUR, true);
                                    if (vapourPeak > 0.0F && vapourOn) {
                                        float t = Math.min(1.0F, vapourAge / vapourDuration);
                                        float curveSize = sampleCurve(KEY_SIZE, t);
                                        float curveAlpha = sampleCurve(KEY_ALPHA, t);
                                        float intensity = vapourPeak * curveAlpha * 0.34F;
                                        if (intensity > 0.004F) {
                                            float size = vapourSize * curveSize;
                                            drawVolume(
                                                    mc,
                                                    frame,
                                                    head.add(vapourOffset),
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
                                                    vapourSeed,
                                                    0.0F);
                                        }
                                    }

                                    drawAberration(mc);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void drawVolume(
            Minecraft mc,
            LevelRenderFrame frame,
            Vec3 head,
            Vec3 axis,
            float time,
            float length,
            float radius,
            float flow,
            float whitenAmount,
            float intensity,
            float coneShape,
            float densityMul,
            float disk,
            float seed,
            float sphereStrength) {
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 camPos = camera.position();
        double camDist = camPos.distanceTo(head);
        float firstPerson = (float) Math.max(0.0, Math.min(1.0, (3.0 - camDist) / 1.5));
        Quaternionf localRotation = null;
        Vec3 localCamPos = Vec3.ZERO;
        Vec3 localAxis = axis;
        Vec3 localBodyCentre = null;
        Vec3 bodyCentre = mc.player == null
                ? head
                : EffectAnchor.origin(mc.player, frame.partialTick().getGameTimeDeltaPartialTick(false), 0.9);
        Vec3 localHead;
        if (mc.player != null && EffectSpace.active(mc.player)) {
            localRotation = EffectSpace.rotation();
            Vec3 playerPos = mc.player.getPosition(frame.partialTick().getGameTimeDeltaPartialTick(false));
            localCamPos = EffectSpace.toLocal(localRotation, camPos.subtract(playerPos));
            localHead = EffectSpace.toLocal(localRotation, head.subtract(playerPos));
            localAxis = EffectSpace.toLocal(localRotation, axis);
            localBodyCentre = EffectSpace.toLocal(localRotation, bodyCentre.subtract(playerPos));
            Vec3 localUp = EffectSpace.up();
            localHead = localUp.scale(0.35).add(localAxis.scale(1.2)).add(EffectOffsets.raw("airflow"));
            if (mc.options.getCameraType().isFirstPerson()) {
                localHead = localCamPos.add(localAxis.scale(2.0));
                localBodyCentre = localCamPos;
            }
        } else {
            localHead = head.subtract(camPos);
            localBodyCentre = bodyCentre.subtract(camPos);
        }

        float tintMix = airflowTint;
        float flameR = (float) (blueFlameR() + (1.0 - blueFlameR()) * tintMix);
        float flameG = (float) (blueFlameG() + (0.55 - blueFlameG()) * tintMix);
        float flameB = (float) (blueFlameB() + (0.18 - blueFlameB()) * tintMix);
        float sharpness = 2.35F + (tailSharpness() - 2.35F) * stage3Ramp;
        Matrix3f inverseViewRotation = RenderHelper.inverseViewRotation();
        Vector3f camForward =
                inverseViewRotation.transform(new Vector3f(0.0F, 0.0F, -1.0F)).normalize();
        Vector3f camUp =
                inverseViewRotation.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
        Vector3f camRight =
                inverseViewRotation.transform(new Vector3f(1.0F, 0.0F, 0.0F)).normalize();
        if (camForward.lengthSquared() < 0.5F) {
            camForward = new Vector3f(camera.forwardVector());
            camUp = new Vector3f(camera.upVector());
            camRight = new Vector3f(camera.leftVector()).negate();
        }

        if (localRotation != null) {
            camForward = localVector(localRotation, camForward);
            camUp = localVector(localRotation, camUp);
            camRight = localVector(localRotation, camRight);
        }

        MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, mc);
        float[] u = new float[48];
        u[0] = time;
        u[1] = intensity;
        u[2] = flow;
        u[3] = whitenAmount;
        u[4] = flameR;
        u[5] = flameG;
        u[6] = flameB;
        u[7] = coneShape;
        u[8] = densityMul;
        u[9] = disk;
        u[10] = seed;
        u[11] = sharpness;
        u[12] = holeRadius();
        u[13] = holeFeather();
        u[14] = holeMin();
        u[15] = firstPerson;
        u[16] = (float) localBodyCentre.x;
        u[17] = (float) localBodyCentre.y;
        u[18] = (float) localBodyCentre.z;
        u[19] = sphereRadius();
        u[20] = sphereFeather();
        u[21] = sphereMin();
        u[22] = sphereStrength * (1.0F - firstPerson);
        u[23] = basis.tanHalfFov();
        u[24] = (float) localCamPos.x;
        u[25] = (float) localCamPos.y;
        u[26] = (float) localCamPos.z;
        u[27] = basis.aspect();
        u[28] = basis.right().x;
        u[29] = basis.right().y;
        u[30] = basis.right().z;
        u[31] = length;
        u[32] = basis.up().x;
        u[33] = basis.up().y;
        u[34] = basis.up().z;
        u[35] = radius;
        u[36] = basis.forward().x;
        u[37] = basis.forward().y;
        u[38] = basis.forward().z;
        u[40] = (float) localHead.x;
        u[41] = (float) localHead.y;
        u[42] = (float) localHead.z;
        u[44] = (float) localAxis.x;
        u[45] = (float) localAxis.y;
        u[46] = (float) localAxis.z;
        try {
            MachRender.drawFullscreenOverlay(
                    "Superflight RawMeteor", METEOR_PIPELINE, METEOR_UBO, MachRender.packFloats(u));
        } catch (Throwable error) {
            // Render failures must not abort frame rendering, and failed skips later passes.
            failed = true;
            LOG.error("raw meteor pass failed", error);
        }
    }

    private static boolean effectEnabled(ConfigSpec.BooleanValue value, boolean fallback) {
        return !FxConfig.SPEC.isLoaded() || value.get();
    }

    public static float holeRadius() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_RADIUS.get().floatValue() : 0.34F;
    }

    public static float holeFeather() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_FEATHER.get().floatValue() : 0.36F;
    }

    public static float holeMin() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_MIN.get().floatValue() : 0.15F;
    }

    private static float sphereRadius() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_SPHERE_RADIUS.get().floatValue() : 1.45F;
    }

    private static float sphereFeather() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_SPHERE_FEATHER.get().floatValue() : 0.25F;
    }

    private static float sphereMin() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.HOLE_SPHERE_MIN.get().floatValue() : 0.3F;
    }

    private static float sphereAmount() {
        if (!FxConfig.SPEC.isLoaded()) {
            return 1.0F;
        } else {
            return FxConfig.HOLE_SPHERE_ENABLED.get() ? 1.0F : 0.0F;
        }
    }

    private static float auraSize() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.AURA_SIZE.get().floatValue() : 1.0F;
    }

    private static float auraDensity() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.AURA_DENSITY.get().floatValue() : 1.0F;
    }

    private static float tailSharpness() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.TAIL_SHARPNESS.get().floatValue() : 4.2F;
    }

    private static float trailLength() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.TAIL_LENGTH.get().floatValue() : 1.15F;
    }

    private static float aberration() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.ABERRATION.get().floatValue() : 1.0F;
    }

    private static float grain() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.GRAIN.get().floatValue() : 0.05F;
    }

    private static float blueFlame() {
        return FxConfig.SPEC.isLoaded() && FxConfig.BLUE_FLAME.get() ? 1.0F : 0.0F;
    }

    private static float blueFlameR() {
        return FxTheme.r();
    }

    private static float blueFlameG() {
        return FxTheme.g();
    }

    private static float blueFlameB() {
        return FxTheme.b();
    }

    private static void drawAberration(Minecraft mc) {
        float amount = aberration();
        if (amount <= 0.0F || fxRamp <= 0.02F) {
            return;
        }

        GpuTextureView copy = MachRender.copyMainColor();
        if (copy == null) {
            return;
        }

        float[] u = new float[8];
        u[0] = amount * fxRamp;
        u[1] = grain() * fxRamp;
        u[2] = (float) (EffectClock.nanos() & 65535L) / 65535.0F;
        u[4] = (float) copy.getWidth(0);
        u[5] = (float) copy.getHeight(0);
        MachRender.drawFullscreenPost(
                "Superflight Aberration", ABERRATION_PIPELINE, ABERRATION_UBO, MachRender.packFloats(u), copy);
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

    private static Vector3f localVector(Quaternionf rotation, Vector3f world) {
        Vec3 local = EffectSpace.toLocal(rotation, new Vec3(world.x, world.y, world.z));
        return new Vector3f((float) local.x, (float) local.y, (float) local.z);
    }
}
