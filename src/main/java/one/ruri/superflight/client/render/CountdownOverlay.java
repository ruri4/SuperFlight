package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.config.ConfigSpec;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.slf4j.Logger;

public class CountdownOverlay {
    private static final Logger LOG = ModLog.forClass(CountdownOverlay.class);
    private static final BindGroupLayout UBO_LAYOUT = BindGroupLayout.builder()
            .withUniform("CountdownParams", UniformType.UNIFORM_BUFFER)
            .build();
    private static final RenderPipeline ALPHA_PIPELINE = MachPipelines.createFullscreenPostPipeline(
            "countdown_alpha", "core/mach_countdown", UBO_LAYOUT, MachPipelines.BLEND_TRANSLUCENT);
    private static final RenderPipeline ADD_PIPELINE = MachPipelines.createFullscreenPostPipeline(
            "countdown_add", "core/mach_countdown", UBO_LAYOUT, MachPipelines.BLEND_ONE_ONE);
    private static int impactFrames;
    private static float burstSpin;
    private static long lastGateLog;
    private static int frameCounter;
    private static boolean failed;
    private static int flashTicks;
    private static final float IMPACT_VISUAL_TIME_SCALE = 0.5F;
    private static int impactTicks;
    private static int chargeOrbCooldown;
    private static float chargeLevel;
    private static float chargePulse;
    private static final Random ORB_RANDOM = new Random();
    private static final Matrix4f levelProjection = new Matrix4f();
    private static final Quaternionf levelRotation = new Quaternionf();
    private static Vec3 levelCamPos = Vec3.ZERO;
    private static boolean levelCaptured;
    private static boolean probed;
    private static float smoothFocusU = 0.5F;
    private static float smoothFocusV = 0.5F;
    private static boolean focusInitialised;

    public static boolean impactActive() {
        return impactTicks > 0;
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null && mc.player != null) {
                Camera camera = mc.gameRenderer.mainCamera();
                levelProjection.set(FabricClientBridge.lastProjectionMatrix());
                levelRotation.set(camera.rotation());
                levelCamPos = camera.position();
                levelCaptured = true;
            }
        }
    }

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level != null && player != null) {
            if (flashTicks > 0) {
                flashTicks--;
            }

            if (impactTicks > 0) {
                impactTicks--;
            }

            int burn = FlightState.current().overdrive().burnTicks();
            if (burn >= 0 && burn <= 4 && flashTicks == 0) {
                flashTicks = 6;
                int configured = FxConfig.SPEC.isLoaded() ? FxConfig.IMPACT_TICKS.get() : 14;
                impactTicks = Math.max(1, Math.round(configured * 0.5F));
                impactFrames = 0;
            }

            tickChargeOrbs();
        }
    }

    private static void tickChargeOrbs() {
        FlightState flight = FlightState.current();
        if (!flight.overdrive().charging()) {
            chargeOrbCooldown = 0;
            chargeLevel = 0.0F;
            ChargeOrbRenderer.reset();
        } else {
            int total = FlightState.Overdrive.COUNTDOWN_TICKS;
            int left = Math.max(0, flight.overdrive().countdownTicksLeft());
            float progress = 1.0F - Math.min(1.0F, (float) left / total);
            chargeLevel = progress;
            if (chargeOrbCooldown > 0) {
                chargeOrbCooldown--;
            }

            if (chargeOrbCooldown <= 0) {
                float remaining = 1.0F - progress;
                int gap = Math.max(1, Math.round(14.0F * remaining * remaining * remaining + 1.0F));
                float duration = 0.1F + 0.42F * remaining;
                float baseRadius = FxConfig.SPEC.isLoaded()
                        ? FxConfig.CHARGE_ORB_RADIUS.get().floatValue()
                        : 9.0F;
                float variance = FxConfig.SPEC.isLoaded()
                        ? FxConfig.CHARGE_ORB_VARIANCE.get().floatValue()
                        : 4.5F;
                float radius = baseRadius + ORB_RANDOM.nextFloat() * variance;
                ChargeOrbRenderer.spawn(Vec3.ZERO, duration, radius, 0.55F + 0.35F * progress);
                chargeOrbCooldown = gap;
                chargePulse = Math.max(chargePulse, 0.65F + 0.35F * progress);
                if (ORB_RANDOM.nextFloat() < 0.3F) {
                    boolean audible = !FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SOUND.get();
                    float master = FxConfig.SPEC.isLoaded()
                            ? (float) FxConfig.MASTER_VOLUME.get().doubleValue()
                            : 1.0F;
                    if (audible) {
                        EffectEditMode.playSound(
                                Minecraft.getInstance().getSoundManager(),
                                SimpleSoundInstance.forUI(
                                        Holder.direct(ModSounds.COUNTDOWN_CRACKLE),
                                        0.95F + progress * 1.25F,
                                        (0.08F + 0.12F * progress) * master));
                    }
                }
            }
        }
    }

    public static void onRenderGuiPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        FlightState flight = FlightState.current();
        if (!ControlPanelScreen.isOpen()) {
            long gateNow = System.currentTimeMillis();
            if (gateNow - lastGateLog > 1000L) {
                lastGateLog = gateNow;
                LOG.debug(
                        "gate: state={} flashTicks={} impactTicks={}",
                        new Object[] {flight.overdrive().phase(), flashTicks, impactTicks});
            }

            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (mc.level != null && player != null && mc.gui.screen() == null && !mc.isPaused()) {
                boolean counting = flight.overdrive().charging();
                float flash = flashTicks / 6.0F;
                if (counting || !(flash <= 0.01F) || impactTicks > 0) {
                    float charge = 0.0F;
                    if (counting) {
                        int total = FlightState.Overdrive.COUNTDOWN_TICKS;
                        charge =
                                1.0F - Math.min(1.0F, (float) flight.overdrive().countdownTicksLeft() / total);
                    }

                    float ramp = charge * charge;
                    boolean firstPerson = mc.options.getCameraType().isFirstPerson()
                            && (!FxConfig.SPEC.isLoaded() || FxConfig.FIRST_PERSON_CLEAN.get());
                    float closeUp = firstPerson ? 0.0F : ramp;
                    float vignette = focusVignette() * closeUp + flash * 0.85F;
                    int width = Math.max(mc.getWindow().getWidth(), 1);
                    int height = Math.max(mc.getWindow().getHeight(), 1);
                    float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                    Vec3 renderPos = player.getPosition(partial);
                    float[] starA = new float[] {0.0F, 0.0F, 0.0F};
                    float[] starB = new float[] {0.0F, 0.0F, 0.0F};
                    boolean firstPersonView = mc.options.getCameraType().isFirstPerson();
                    if (counting && starEnabled()) {
                        starA = firstPersonView
                                ? new float[] {0.5F, 0.5F, 1.0F}
                                : project(mc, starAnchor(player, renderPos), width, height);
                    }

                    float starAnim = 0.7F + 0.3F * Math.min(1.0F, charge / 0.85F);
                    if (counting && flight.overdrive().countdownTicksLeft() <= 20) {
                        long ticks = mc.level == null ? 0L : mc.level.getGameTime();
                        float twinkle = (float) (Math.sin(ticks * 1.1) * 0.5 + 0.5);
                        starAnim *= 0.5F + 0.5F * twinkle;
                    }

                    float starStrength = ramp * 1.75F * starAnim * (1.0F + chargeLevel * 1.8F);
                    float[] raw = project(mc, renderPos.add(0.0, 0.95, 0.0), width, height);
                    if (raw[2] > 0.0F) {
                        if (!focusInitialised) {
                            smoothFocusU = raw[0];
                            smoothFocusV = raw[1];
                            focusInitialised = true;
                        } else {
                            smoothFocusU = smoothFocusU + (raw[0] - smoothFocusU) * 0.35F;
                            smoothFocusV = smoothFocusV + (raw[1] - smoothFocusV) * 0.35F;
                        }
                    } else if (!focusInitialised) {
                        smoothFocusU = 0.5F;
                        smoothFocusV = 0.5F;
                    }

                    chargePulse *= 0.86F;
                    if (chargePulse < 0.01F) {
                        chargePulse = 0.0F;
                    }

                    float halo = focusHalo() * closeUp * (1.0F + chargePulse * 2.6F);
                    float[] u = new float[40];
                    u[0] = width;
                    u[1] = height;
                    u[2] = vignette;
                    u[3] = flash;
                    u[4] = halo;
                    u[5] = starStrength;
                    u[6] = starSize();
                    u[8] = starA[0];
                    u[9] = starA[1];
                    u[10] = starA[2];
                    u[11] = impactTicks > 0 ? 1.0F : 0.0F;
                    u[12] = starB[0];
                    u[13] = starB[1];
                    u[14] = starB[2];
                    u[15] = impactTicks > 0 ? (float) (System.nanoTime() & 65535L) / 65535.0F : 0.0F;
                    u[16] = smoothFocusU;
                    u[17] = smoothFocusV;
                    u[18] = 1.0F;
                    u[29] = impactTicks > 0 && invertEnabled() && (impactTicks & 1) == 0 ? 1.0F : 0.0F;
                    if (!failed) {
                        try {
                            if (impactTicks > 0) {
                                if ((impactFrames & 1) == 1) {
                                    GpuTextureView sceneCopy = SceneCopies.copyMainColor();
                                    if (sceneCopy != null) {
                                        drawPass(ALPHA_PIPELINE, u, 3, flash, sceneCopy);
                                    }
                                } else {
                                    drawPass(ALPHA_PIPELINE, u, 1, 0.62F, MachRender.dummyTextureView());
                                }

                                impactFrames++;
                            }

                            frameCounter++;
                            if (impactTicks <= 0) {
                                drawPass(ALPHA_PIPELINE, u, 0, flash, MachRender.dummyTextureView());
                            }

                            if (flash > 0.01F && impactTicks <= 0) {
                                drawPass(ALPHA_PIPELINE, u, 1, flash, MachRender.dummyTextureView());
                            }

                            if (halo > 0.01F || starStrength > 0.01F) {
                                drawPass(ADD_PIPELINE, u, 2, flash, MachRender.dummyTextureView());
                            }
                        } catch (Throwable error) {
                            // Render failures must not abort frame rendering, and failed skips later passes.
                            failed = true;
                            LOG.error("countdown overlay draw failed", error);
                        }
                    }
                }
            }
        }
    }

    private static void drawPass(
            RenderPipeline pipeline, float[] u, int mode, float flashOverride, GpuTextureView scene) {
        u[3] = flashOverride;
        u[7] = (float) mode;
        MachRender.drawFullscreenPost(
                "Superflight Countdown", pipeline, "CountdownParams", GpuUploads.packFloats(u), scene);
    }

    private static float[] project(Minecraft mc, Vec3 world, int width, int height) {
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 camPos = camera.position();
        Vec3 rel = world.subtract(camPos);
        Vector3f basisForward = new Vector3f();
        Vector3f basisUp = new Vector3f();
        Vector3f basisRight = new Vector3f();
        RawMeteorRenderer.stageCameraBasis(basisForward, basisUp, basisRight);
        Vec3 forward = new Vec3(basisForward.x, basisForward.y, basisForward.z);
        Vec3 up = new Vec3(basisUp.x, basisUp.y, basisUp.z);
        Vec3 right = new Vec3(basisRight.x, basisRight.y, basisRight.z);
        double depth = rel.dot(forward);
        if (depth <= 0.1) {
            probeOnce(mc, camera, world, "behind", 0.0, 0.0);
            return new float[] {0.0F, 0.0F, 0.0F};
        } else {
            double tanHalf = tanHalfFov(mc);
            double aspect = (double) Math.max(width, 1) / Math.max(height, 1);
            double x = rel.dot(right) / (depth * tanHalf * aspect);
            double y = rel.dot(up) / (depth * tanHalf);
            float u = (float) (x * 0.5 + 0.5);
            float v = (float) (y * 0.5 + 0.5);
            probeOnce(mc, camera, world, "ok", u, v);
            return new float[] {u, v, 1.0F};
        }
    }

    private static void probeOnce(Minecraft mc, Camera camera, Vec3 world, String state, double u, double v) {
        if (!probed) {
            probed = true;
            LOG.debug(
                    "focus probe: state={} cam=({},{},{}) target=({},{},{}) uv=({},{}) tanHalf={} fovMult={}",
                    new Object[] {
                        state,
                        fmt(camera.position().x),
                        fmt(camera.position().y),
                        fmt(camera.position().z),
                        fmt(world.x),
                        fmt(world.y),
                        fmt(world.z),
                        fmt(u),
                        fmt(v),
                        fmt(tanHalfFov(mc)),
                        fmt(FlightFov.getFovMultiplier())
                    });
        }
    }

    private static String fmt(double value) {
        return String.format("%.3f", value);
    }

    private static float tanHalfFov(Minecraft mc) {
        float stage = RawMeteorRenderer.stageTanHalfFov();
        if (stage > 1.0E-4F) {
            return stage;
        }

        double base = ((Integer) mc.options.fov().get()).intValue();
        float multiplier = FlightFov.getFovMultiplier();
        if ((!FxConfig.SPEC.isLoaded()
                        || FxConfig.FOV_IN_FIRST_PERSON.get()
                        || !mc.options.getCameraType().isFirstPerson())
                && !CameraController.isFlybyActive()) {
            multiplier = Math.max(1.0F, multiplier);
        }

        double effective = base * Math.max(0.2, multiplier);
        effective = Math.min(effective, 178.0);
        return (float) Math.tan(Math.toRadians(effective * 0.5));
    }

    private static float arcIntensity() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.ARC_INTENSITY.get().floatValue() : 1.0F;
    }

    private static float focusVignette() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.FOCUS_VIGNETTE.get().floatValue() : 0.62F;
    }

    private static boolean arcsEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_ARCS.get();
    }

    private static boolean invertEnabled() {
        return FxConfig.SPEC.isLoaded() && FxConfig.IMPACT_INVERT.get();
    }

    private static float cfgFloat(ConfigSpec.DoubleValue value, float fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get().floatValue() : fallback;
    }

    private static float focusHalo() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.FOCUS_HALO.get().floatValue() : 0.55F;
    }

    private static float starSize() {
        return FxConfig.SPEC.isLoaded() ? FxConfig.FOCUS_STAR_SIZE.get().floatValue() : 1.15F;
    }

    private static boolean starEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.FOCUS_STAR_ENABLED.get();
    }

    private static Vec3 starAnchor(LocalPlayer player, Vec3 renderPos) {
        double dx = FxConfig.SPEC.isLoaded() ? FxConfig.FOCUS_STAR_X.get() : 0.0;
        double dy = (FxConfig.SPEC.isLoaded() ? FxConfig.FOCUS_STAR_Y.get() : 0.9) - 0.9;
        double dz = FxConfig.SPEC.isLoaded() ? FxConfig.FOCUS_STAR_Z.get() : 0.0;
        Vec3 anchor = renderPos
                .add(EffectAnchor.modelLocal(player, 0.0, 1.0, 0.0))
                .add(EffectOffsets.worldOffset(player, "orb"));
        return anchor.add(EffectAnchor.modelLocal(player, dx, dy, dz));
    }
}
