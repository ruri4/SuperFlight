package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.flight.FlightState;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.config.ConfigSpec;
import org.slf4j.Logger;

public class PostFxHandler {
    private static final Logger LOG = one.ruri.superflight.ModLog.forClass(PostFxHandler.class);
    private static final BindGroupLayout SONIC_BOOM_UBO = MachPipelines.uboLayout("SonicBoomParams");
    private static final RenderPipeline PIPELINE = MachPipelines.createFullscreenPostPipeline(
            "sonic_boom", "post/mach_sonic_boom", SONIC_BOOM_UBO, MachPipelines.BLEND_OPAQUE);
    private static boolean failed;

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            {
                if (failed || !cfgBool(FxConfig.ENABLE_POST_FX, true)) {
                    return;
                }

                boolean active = ClientFxHandler.isOverStart();
                float secondsSinceBoom = FlightBooms.getSecondsSinceBoom();
                boolean boomPhase = secondsSinceBoom >= 0.0F && secondsSinceBoom < 1.2F;
                boolean charging = ClientFxHandler.getChargeProgress() > 0.001F;
                if (!active && !boomPhase && !charging) {
                    return;
                }

                Minecraft mc = Minecraft.getInstance();
                if (mc.level == null) {
                    return;
                }

                try {
                    float intensity = Math.min(1.0F, Math.max(0.0F, ClientFxHandler.getIntensity()));
                    float throttle = active ? 0.6F + 0.4F * intensity : 0.0F;
                    float ripple = secondsSinceBoom < 0.0F ? 2.0F : Math.min(2.0F, secondsSinceBoom);
                    float charge = ClientFxHandler.getChargeProgress();
                    float chargeShake = charge * charge * 0.85F * (float) cfgDouble(FxConfig.CHARGE_SHAKE, 1.0);
                    float boomShake = secondsSinceBoom < 0.0F ? 0.0F : Math.max(0.0F, 1.0F - secondsSinceBoom * 3.0F);
                    float takeoff = Math.max(chargeShake, boomShake);
                    float time = (float) mc.level.getGameTime() * 0.05F;
                    int stage = FlightState.current().stage();
                    float shakeScale = 1.0F;
                    if (cfgBool(FxConfig.ENABLE_SHAKE, true)) {
                        double defaultTop;
                        double configuredTop;
                        float stageBias;
                        if (stage == 1) {
                            defaultTop = 0.5;
                            configuredTop = cfgDouble(FxConfig.PUSH_BUZZ_DEG, defaultTop);
                            stageBias = 0.85F;
                        } else if (stage == 2) {
                            defaultTop = 0.83;
                            configuredTop = cfgDouble(FxConfig.MAX_BUZZ_DEG, defaultTop);
                            stageBias = 1.0F;
                        } else {
                            defaultTop = 1.6;
                            configuredTop = cfgDouble(FxConfig.OVERDRIVE_BUZZ_DEG, defaultTop);
                            stageBias = 1.0F;
                        }

                        double ratio = defaultTop > 1.0E-4 ? configuredTop / defaultTop : 1.0;
                        shakeScale = (float) (stageBias * Math.max(0.0, ratio));
                        if (stage >= 3 && !FlightShake.odShakeEnabled()) {
                            shakeScale = 0.0F;
                        }
                    } else {
                        shakeScale = 0.0F;
                    }

                    GpuTextureView sceneCopy = SceneCopies.copyMainColor();
                    if (sceneCopy == null) {
                        return;
                    }

                    GpuBufferSlice ubo = GpuUploads.uploadUniform(
                            GpuUploads.packFloats(throttle, ripple, time, takeoff, shakeScale, 0.0F, 0.0F, 0.0F));
                    try (RenderPass pass = MachRender.openMainColorPass("Superflight SonicBoom")) {
                        pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, pass.activeSubpass()));
                        pass.setUniform("InSampler", sceneCopy, MachRender.linearClampSampler());
                        pass.setUniform("SonicBoomParams", ubo);
                        pass.draw(3, 1, 0, 0);
                    }
                } catch (Throwable error) {
                    // Render failures must not abort frame rendering, and failed skips later passes.
                    failed = true;
                    LOG.warn("sonic_boom post fx disabled: {}", error.toString());
                }
            }
        }
    }

    private static boolean cfgBool(ConfigSpec.BooleanValue value, boolean fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }

    private static double cfgDouble(ConfigSpec.DoubleValue value, double fallback) {
        return FxConfig.SPEC.isLoaded() ? value.get() : fallback;
    }
}
