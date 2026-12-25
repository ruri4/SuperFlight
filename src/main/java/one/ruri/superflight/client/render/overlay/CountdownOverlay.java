package one.ruri.superflight.client.render.overlay;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.state.FlightState;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.client.ui.panel.ControlPanelScreen;
import one.ruri.superflight.config.client.*;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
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

    private static long lastGateLog;

    private static boolean failed;
    private static int flashTicks;

    private static int impactTicks;
    private static final Matrix4f levelProjection = new Matrix4f();
    private static final Quaternionf levelRotation = new Quaternionf();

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
                int configured = CountdownSettings.IMPACT_TICKS.get();
                impactTicks = Math.max(1, Math.round(configured * 0.5F));
                impactFrames = 0;
            }

            CountdownOrbs.tickChargeOrbs();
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
                    boolean firstPerson =
                            mc.options.getCameraType().isFirstPerson() && EffectSettings.FIRST_PERSON_CLEAN.get();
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
                                : CountdownProjection.project(
                                        mc, CountdownProjection.starAnchor(player, renderPos), width, height);
                    }

                    float starAnim = 0.7F + 0.3F * Math.min(1.0F, charge / 0.85F);
                    if (counting && flight.overdrive().countdownTicksLeft() <= 20) {
                        long ticks = mc.level == null ? 0L : mc.level.getGameTime();
                        float twinkle = (float) (Math.sin(ticks * 1.1) * 0.5 + 0.5);
                        starAnim *= 0.5F + 0.5F * twinkle;
                    }

                    float starStrength = ramp * 1.75F * starAnim * (1.0F + CountdownOrbs.chargeLevel * 1.8F);
                    float[] raw = CountdownProjection.project(mc, renderPos.add(0.0, 0.95, 0.0), width, height);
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

                    CountdownOrbs.chargePulse *= 0.86F;
                    if (CountdownOrbs.chargePulse < 0.01F) {
                        CountdownOrbs.chargePulse = 0.0F;
                    }

                    float halo = focusHalo() * closeUp * (1.0F + CountdownOrbs.chargePulse * 2.6F);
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

    private static float focusVignette() {
        return CountdownSettings.FOCUS_VIGNETTE.get().floatValue();
    }

    private static boolean invertEnabled() {
        return CountdownSettings.IMPACT_INVERT.get();
    }

    private static float focusHalo() {
        return CountdownSettings.FOCUS_HALO.get().floatValue();
    }

    private static float starSize() {
        return CountdownSettings.FOCUS_STAR_SIZE.get().floatValue();
    }

    private static boolean starEnabled() {
        return CountdownSettings.FOCUS_STAR_ENABLED.get();
    }
}
