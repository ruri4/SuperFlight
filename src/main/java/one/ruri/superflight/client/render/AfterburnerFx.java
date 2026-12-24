package one.ruri.superflight.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.ModSounds;
import one.ruri.superflight.client.audio.ThrusterEngineAudio;
import one.ruri.superflight.client.flight.DabrBoost;
import one.ruri.superflight.client.flight.FlightBinds;
import one.ruri.superflight.client.flight.RealisticFlight;
import one.ruri.superflight.client.flight.SpeedLock;
import one.ruri.superflight.client.flight.Stage3Sequence;
import one.ruri.superflight.client.flight.Throttle;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

public final class AfterburnerFx {
    private static final Logger LOG = ModLog.forClass(AfterburnerFx.class);
    private static final double CIRCLE_RADIUS = 0.14;
    private static final double CIRCLE_DRAW_UP = 0.09090909090909091;
    private static final double CIRCLE_DRAW_DOWN = 0.11904761904761904;
    private static final double PLUME_RISE = 0.3;
    private static final double PLUME_FALL = 0.05;
    private static final BindGroupLayout CIRCLE_UBO = MachRender.uboLayout("AbCircleParams");
    private static final RenderPipeline CIRCLE_PIPELINE = MachRender.createFullscreenOverlayPipeline(
            "ab_circle", "core/mach_ab_circle", CIRCLE_UBO, MachRender.BLEND_ONE_ONE);
    private static final BindGroupLayout PLUME_UBO = MachRender.uboLayout("AbPlumeParams");
    private static final BindGroupLayout PLUME_DEPTH_SAMPLER = MachRender.samplerLayout("uDepthTex");
    private static final RenderPipeline PLUME_PIPELINE = MachRender.createFullscreenDepthOverlayPipeline(
            "ab_plume", "core/mach_ab_plume", PLUME_UBO, PLUME_DEPTH_SAMPLER, MachRender.BLEND_ONE_ONE);
    private static final BindGroupLayout THRUSTER_UBO = MachRender.uboLayout("AbThrusterParams");
    private static final BindGroupLayout THRUSTER_TEX_SAMPLER = MachRender.samplerLayout("uTex");
    private static final BindGroupLayout THRUSTER_DEPTH_SAMPLER = MachRender.samplerLayout("uDepthTex");
    private static final VertexFormat THRUSTER_FORMAT = VertexFormat.builder(0)
            .addAttribute("aPos", GpuFormat.RGB32_FLOAT)
            .addAttribute("aNormal", GpuFormat.RGB32_FLOAT)
            .addAttribute("aSmooth", GpuFormat.RGB32_FLOAT)
            .addAttribute("aUv", GpuFormat.RG32_FLOAT)
            .addAttribute("aKind", GpuFormat.R32_FLOAT)
            .build();
    private static final RenderPipeline THRUSTER_SOLID_PIPELINE = MachRender.create3DPipeline(
            "ab_thruster_solid",
            "core/mach_ab_thruster",
            "core/mach_ab_thruster",
            THRUSTER_FORMAT,
            PrimitiveTopology.TRIANGLES,
            null,
            MachRender.BLEND_TRANSLUCENT,
            false,
            THRUSTER_UBO,
            THRUSTER_TEX_SAMPLER,
            THRUSTER_DEPTH_SAMPLER);
    private static final RenderPipeline THRUSTER_WIRE_PIPELINE = MachRender.create3DPipeline(
            "ab_thruster_wire",
            "core/mach_ab_thruster",
            "core/mach_ab_thruster",
            THRUSTER_FORMAT,
            PrimitiveTopology.DEBUG_LINES,
            null,
            MachRender.BLEND_ONE_ONE,
            false,
            THRUSTER_UBO,
            THRUSTER_TEX_SAMPLER,
            THRUSTER_DEPTH_SAMPLER);
    private static boolean initialized;
    private static final boolean SHOW_MAGIC_CIRCLE = false;
    private static final double THRUSTER_MACH_ON = 0.75;
    private static final double THRUSTER_BUILD_SECONDS = 0.5;
    private static final double THRUSTER_BOOST_SECONDS = 0.18;
    private static final double THRUSTER_FOLD_SECONDS = 0.45;
    private static final double THRUSTER_RISE = 0.1;
    private static final double THRUSTER_RISE_BOOST = 0.2777777777777778;
    private static final double THRUSTER_FALL = 0.1111111111111111;
    private static final double THRUSTER_FLAME_RISE = 0.075;
    private static final float MODEL_ANCHOR_LIMIT = (float) Math.toRadians(25.0);
    private static long lastDrawnFrameStamp = -9223372036854775808L;
    private static final float NOZZLE_RADIUS = 0.28125F;
    private static double thrusterScale = 0.85;
    private static boolean thrusterBuildSounded;
    private static boolean thrusterStowSounded;
    private static boolean boostSequence;
    private static boolean boostFired;
    private static int boostSequenceTicks;
    private static int boostBurstDelayTicks;
    private static final int BOOST_BURST_DELAY_TICKS = 3;
    private static int boostFlameTicks;
    private static double reveal;
    private static final float[] THRUSTER_BOXES = new float[] {
        -3.5F, 2.0F, -5.8F, 3.5F, 3.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -3.5F, -3.0F, -5.8F, 3.5F, -2.0F, -4.4F,
        0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -3.5F, -2.0F, -5.8F, -2.5F, 2.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 2.5F,
        -2.0F, -5.8F, 3.5F, 2.0F, -4.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -4.1F, 2.5F, -4.4F, 4.1F, 3.5F, -0.6F, 0.0F,
        0.0F, 0.0F, 0.0F, 0.0F, -4.1F, -3.5F, -4.4F, 4.1F, -2.5F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.1F, -2.5F,
        -4.4F, -3.1F, 2.5F, -0.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.1F, -2.5F, -4.4F, 4.1F, 2.5F, -0.6F, 0.0F, 0.0F,
        0.0F, 0.0F, 0.0F, -4.7F, 3.0F, -0.6F, 4.7F, 4.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.7F, -4.0F, -0.6F, 4.7F,
        -3.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -4.7F, -3.0F, -0.6F, -3.7F, 3.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
        3.7F, -3.0F, -0.6F, 4.7F, 3.0F, 3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F,
        0.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 45.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F,
        1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 90.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 135.0F,
        0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 180.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F,
        3.0F, 1.116F, 3.5F, 4.4F, 225.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 270.0F, 0.0F,
        0.0F, 3.7F, 2.0F, -1.116F, 1.9F, 3.0F, 1.116F, 3.5F, 4.4F, 315.0F, 0.0F, 0.0F, 3.7F, 2.0F, -1.715F, 3.4F, 3.6F,
        1.715F, 4.9F, 4.4F, 0.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 45.0F, 0.0F, 0.0F,
        4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 90.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F,
        4.9F, 4.4F, 135.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 180.0F, 0.0F, 0.0F, 4.0F,
        0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 225.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F,
        4.9F, 4.4F, 270.0F, 0.0F, 0.0F, 4.0F, 0.0F, -1.715F, 3.4F, 3.6F, 1.715F, 4.9F, 4.4F, 315.0F, 0.0F, 0.0F, 4.0F,
        0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 0.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F,
        5.3F, 45.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 90.0F, 0.0F, 0.0F, 4.85F, 0.0F,
        -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 135.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F,
        5.3F, 180.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 225.0F, 0.0F, 0.0F, 4.85F, 0.0F,
        -1.695F, 3.6F, 4.4F, 1.695F, 4.6F, 5.3F, 270.0F, 0.0F, 0.0F, 4.85F, 0.0F, -1.695F, 3.6F, 4.4F, 1.695F, 4.6F,
        5.3F, 315.0F, 0.0F, 0.0F, 4.85F, 0.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 0.0F, 0.0F, 0.0F, 5.7F, 3.0F,
        -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 45.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F,
        90.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 135.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F,
        4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 180.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 225.0F,
        0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F, 5.3F, 2.025F, 5.3F, 6.1F, 270.0F, 0.0F, 0.0F, 5.7F, 3.0F, -2.025F, 4.5F,
        5.3F, 2.025F, 5.3F, 6.1F, 315.0F, 0.0F, 0.0F, 5.7F, 3.0F, -3.6F, 4.0F, -0.2F, -2.4F, 4.8F, 2.8F, 0.0F, 0.0F,
        0.0F, 0.0F, 1.0F, 2.4F, 4.0F, -0.2F, 3.6F, 4.8F, 2.8F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -1.2F, 3.5F, -3.4F, 1.2F,
        4.0F, 2.2F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, -2.0F, 3.5F, -4.2F, 2.0F, 3.9F, -3.2F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F,
        -4.85F, -1.6F, 0.2F, -4.7F, 1.6F, 3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.0F, 4.7F, -1.6F, 0.2F, 4.85F, 1.6F, 3.0F,
        0.0F, 0.0F, 0.0F, 0.0F, 3.0F, -4.6F, -4.6F, -0.4F, -3.8F, -4.0F, 3.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F, 3.8F,
        -4.6F, -0.4F, 4.6F, -4.0F, 3.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F
    };
    private static int thrusterSolidVerts;
    private static int thrusterWireVerts;
    private static float[] thrusterSolidCpu;
    private static float[] thrusterSortedCpu;
    private static float[] thrusterWireCpu;
    private static int thrusterTriangles;
    private static long[] thrusterSortKeys = new long[0];
    private static double passMach;
    static final Identifier JETPACK_TEXTURE =
            Identifier.fromNamespaceAndPath("superflight", "textures/effect/jetpack.png");
    private static boolean thrusterMeshTextured;
    private static @Nullable GpuTextureView passDepthView;
    private static @Nullable GpuTextureView remoteDepthView;
    private static int bodyDepthScreenW = 1;
    private static int bodyDepthScreenH = 1;
    private static boolean pilotDepthReady;
    private static Vec3 passLightDir = new Vec3(0.35, 0.8, 0.5);
    private static Vec3 passSkyDir = new Vec3(0.0, 1.0, 0.0);
    private static boolean failed;
    private static double draw;
    private static double plume;
    private static final float PX = 0.016129032F;
    private static final float TUNE_LENGTH = 3.0938F;
    private static final float TUNE_MOUTH = 0.15750967F;
    private static final float TUNE_TIP = 0.026209679F;
    private static final float TUNE_EXPO = 1.0F;
    private static final float TUNE_TUBE_OPACITY = 10.0F;
    private static final float TUNE_TUBE_FADE = 2.25F;
    private static final float TUNE_CORE_BRIGHT = 40.0F;
    private static final float TUNE_CORE_CLEAR = 1.0F;
    private static final float TUNE_HOLLOW_START = -0.67F;
    private static final float TUNE_HOLLOW_SPAN = 1.32F;
    private static final float TUNE_EDGE_BRIGHT = 13.5F;
    private static final float TUNE_EDGE_DECAY = 0.25F;
    private static final float TUNE_OUT_BRIGHT = 0.0F;
    private static final float TUNE_OUT_WIDTH = 0.0F;
    private static final float TUNE_OUT_FALLOFF = 0.05F;
    private static final float TUNE_IN_BRIGHT = 0.35F;
    private static final float TUNE_IN_WIDTH = 0.2F;
    private static final float TUNE_IN_FALLOFF = 0.05F;
    private static final float TUNE_EDGE_TAIL = 0.95F;
    private static final float TUNE_TUBE_GLOW = 0.4F;
    private static final float TUNE_FLOW_BRIGHT = 17.5F;
    private static final float TUNE_FLOW_SPEED = 46.0F;
    private static final float TUNE_FLOW_SPREAD = 0.48F;
    private static final float TUNE_FLOW_DIA = 1.28F;
    private static final float TUNE_FLOW_OFFSET = 5.0F;
    private static final float TUNE_WAKE_OFFSET = -0.0625F;
    private static final float TUNE_RING_OFFSET = 0.0F;
    private static final float TUNE_HALO_WIDTH = 0.02F;
    private static final float TUNE_MAGENTA_WIDTH = 0.16F;
    private static final float TUNE_RING_CORE_W = 0.5F;
    private static final float TUNE_CORE_RADIUS = 1.07F;
    private static final float TUNE_DISC_SOFT = 2.2F;
    private static final float TUNE_RING_SHAKE = 0.0094F;
    private static final float TUNE_RING_SHAKE_FREQ = 60.0F;
    private static final float TUNE_RING_FLICKER = 0.19F;
    private static final float TUNE_EMERGE_SPEED = 0.0F;
    private static final float TUNE_EDGE_SPEED = 0.9F;
    private static final float TUNE_RIM_RADIUS = 1.17F;
    private static final float TUNE_RIM_THICK = 0.01F;
    private static final float TUNE_RIM_NOISE_FREQ = 10.0F;
    private static final float TUNE_RIM_SPEED = 86.5F;
    private static final float TUNE_RIM_NOISE = 2.12F;
    private static final float TUNE_EMERGE_CARVE = 0.45F;
    private static final float TUNE_MID_CLEAR = 1.0F;
    private static final float TUNE_AIR_BRIGHT = 65.0F;
    private static final float TUNE_AIR_DIA = 0.43F;
    private static final float TUNE_AIR_THICK = 0.204F;
    private static final float TUNE_AIR_LEN = 0.3563F;
    private static final float TUNE_AIR_NOISE = 1.2F;
    private static final float TUNE_AIR_NOISE_FREQ = 8.0F;
    private static final float TUNE_AIR_SPEED = 25.5F;
    private static final float TUNE_AIR_DECAY = 1.9F;
    private static final float TUNE_AIR_OFFSET = -0.2812F;
    private static final float TUNE_AIR_TAIL = 0.9F;
    private static final float TUNE_AIR_FADE_IN = 0.35F;
    private static final float TUNE_FLOW_DECAY = 2.65F;
    private static final float TUNE_TEX_CONTRAST = 1.9F;
    private static final float TUNE_STREAK_LEN = 2.05F;
    private static final float TUNE_STREAK_WIDTH = 0.85F;
    private static final float TUNE_FLOW_TAIL = 0.67F;
    private static final float TUNE_EDGE_NOISE = 8.0F;
    private static final float TUNE_EDGE_NOISE_FREQ = 0.0F;
    private static final float TUNE_OPACITY = 1.5F;
    private static final float TUNE_CELL_COUNT = 31.0F;
    private static final float TUNE_CELL_START = 0.11F;
    private static final float TUNE_CELL_SPACING = 0.08F;
    private static final float TUNE_CELL_DIA = 0.94F;
    private static final float TUNE_RING_BRIGHT = 5.25F;
    private static final float TUNE_RING_WIDTH = 0.02016129F;
    private static final float TUNE_RING_DECAY = 2.25F;
    private static final float TUNE_RING_TAIL = 1.0F;
    private static final float TUNE_RING_NOISE = 0.7F;
    private static final float TUNE_RING_NOISE_FREQ = 59.0F;
    private static final float TUNE_WAKE_BRIGHT = 3.75F;
    private static final float TUNE_WAKE_DECAY = 3.2F;
    private static final float TUNE_WAKE_LEN = 0.26F;
    private static final float TUNE_WAKE_WIDTH = 0.31F;
    private static final float TUNE_WAKE_DIA = 1.14F;
    private static final float TUNE_WAKE_TAIL = 1.0F;
    private static final float TUNE_WAKE_NOISE = 0.8F;
    private static final float TUNE_WAKE_NOISE_FREQ = 0.0F;
    private static final float TUNE_NOZZLE_DISC = 5.4F;
    private static final float TUNE_NOZZLE_SIZE = 3.9F;
    private static final float TUNE_MAGENTA = 2.35F;
    private static final float TUNE_MAGENTA_RADIUS = 0.63F;
    private static final float TUNE_SHELL_W = 0.17F;
    private static final float TUNE_RING_AX = 0.3F;
    private static final float TUNE_RING_RAD = 0.47F;
    private static final float TUNE_WAKE_AX = 10.3F;
    private static final float TUNE_EXPOSURE = 0.35F;
    private static boolean remoteOverdrivePalette;
    private static boolean remotePassActive;
    private static int remoteSavedProgram;
    private static int remoteSavedVao;
    private static boolean remoteSavedDepth;
    private static boolean remoteSavedBlend;
    private static boolean remoteSavedCull;
    private static boolean remoteSavedDepthMask;
    private static int remoteSavedActiveTexture;
    private static int remoteSavedTexture0;
    private static int remoteSavedTexture1;
    private static int remoteSceneDepth = -1;
    private static int remoteSceneWidth = 1;
    private static int remoteSceneHeight = 1;

    public static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player != null && mc.level != null && !mc.isPaused()) {
            int stage = DabrBoost.getStage();
            boolean powered = stage >= 1 || EffectEditMode.isActive();
            boolean countingDown = stage == 3 && Stage3Sequence.getState() == 1;

            draw = Math.max(0.0, draw - 0.11904761904761904);
            double target = 0.0;
            boolean speedLocked = SpeedLock.isLocked();
            if (powered && !countingDown && (player.isFallFlying() || RealisticFlight.isRealisticFlying(player))) {
                target = Throttle.value();
                if (speedLocked) {
                    target = 1.0;
                }

                if (DabrBoost.isOverdriveBurning()) {
                    target = Math.max(target, 0.92);
                }
            }

            boolean editing = EffectEditMode.isActive()
                    && (EffectEditMode.isEditing("afterburner") || EffectEditMode.isEditing("thruster"));
            boolean placing = false;
            if (editing) {
                reveal = 1.0;
                plume = Math.max(plume, 0.9);
            }

            thrusterScale = EffectOffsets.scale("thruster");
            boolean flyingNow =
                    player.isFallFlying() || RealisticFlight.isRealisticFlying(player) || EffectEditMode.isActive();
            double mach = player.getDeltaMovement().length() / DabrBoost.mach1Speed();
            passMach = mach;
            boolean burningOverdrive = DabrBoost.isOverdriveBurning();
            boolean leverOpen = Throttle.value() > 0.05;
            boolean thrustOn = leverOpen || speedLocked;
            boolean boostBuilding = boostSequence && !boostFired;
            boolean jetpackOn = jetpackVisualsEnabled();
            boolean canCarryThruster = powered && flyingNow && jetpackOn;
            boolean wantThruster = canCarryThruster && (boostBuilding || thrustOn && mach >= 0.75);
            if (!placing) {
                if (!wantThruster) {
                    if (plume <= 0.05 || !canCarryThruster) {
                        if (reveal > 0.02 && !thrusterStowSounded) {
                            thrusterStowSounded = true;
                            playThrusterSound(ModSounds.THRUSTER_STOW, 0.9F * thrusterGain(), 1.0F);
                        }

                        reveal = Math.max(0.0, reveal - 0.1111111111111111);
                    }
                } else {
                    boolean fast = boostBuilding || burningOverdrive;
                    reveal = Math.min(1.0, reveal + (fast ? 0.2777777777777778 : 0.1));
                    if (!thrusterBuildSounded) {
                        thrusterBuildSounded = true;
                        thrusterStowSounded = false;
                        if (fast) {
                            playThrusterSound(ModSounds.THRUSTER_DEPLOY_FAST, 1.0F * thrusterGain(), 1.0F);
                        } else {
                            playBuildSound();
                        }
                    }

                    if (boostBuilding && reveal >= 0.999 && ++boostBurstDelayTicks >= 3) {
                        fireBoostBurst();
                    }
                }

                if (reveal < 0.999) {
                    target *= smoothStep(0.85, 1.0, reveal);
                }

                if (boostBuilding && reveal >= 0.999) {
                    target = 0.0;
                }

                if (reveal <= 0.02) {
                    thrusterBuildSounded = false;
                    thrusterStowSounded = false;
                    boostSequence = false;
                    boostFired = false;
                    boostSequenceTicks = 0;
                    boostBurstDelayTicks = 0;
                }

                if (boostSequence && !boostFired && ++boostSequenceTicks > 30) {
                    fireBoostBurst();
                }

                if (boostFlameTicks > 0) {
                    boostFlameTicks--;
                    target = 1.0;
                }
            }

            if (!placing && !jetpackOn) {
                reveal = 0.0;
                plume = 0.0;
                target = 0.0;
            } else if (!placing && (countingDown || Stage3Sequence.isBurning())) {
                double keep = Stage3Sequence.modelWireKeep(0.0F);
                reveal = Math.min(reveal, keep);
                plume = Math.min(plume, keep);
                target = Math.min(target, keep);
            }

            double flameRise = burningOverdrive ? 0.55 : 0.075;
            boolean braking = FlightBinds.throttleDown();
            double flameFall = flyingNow && !braking ? 0.05 : 0.3;
            plume = plume + (target - plume) * (target > plume ? flameRise : flameFall);
            ThrusterEngineAudio.tick(!placing && reveal > 0.05, plume, target > plume + 0.01, braking);
        }
    }

    public static void onRenderAfterEntities(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            if (frame != null) {
                Minecraft entityStage = Minecraft.getInstance();
                if (!pilotDepthReady && entityStage.player != null && entityStage.level != null) {
                    capturePilotDepth(entityStage, frame.partialTick().getGameTimeDeltaPartialTick(false));
                }
            }
        }
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            if (frame != null) {
                if (!(draw <= 0.01) || !(plume <= 0.01) || !(reveal <= 0.01)) {
                    Minecraft mc = Minecraft.getInstance();
                    LocalPlayer player = mc.player;
                    if (player != null && mc.level != null) {
                        if (mc.options == null || !mc.options.getCameraType().isFirstPerson()) {
                            if (!FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SHOCKWAVES.get()) {
                                RenderSystem.assertOnRenderThread();
                                if (ensureInitialized()) {
                                    float partial = frame.partialTick().getGameTimeDeltaPartialTick(false);
                                    double time = (float) mc.level.getGameTime() + partial;
                                    Camera camera = mc.gameRenderer.mainCamera();
                                    Vec3 camPos = camera.position();
                                    Vec3 playerPos = player.getPosition(partial);
                                    boolean modelSpace = EffectSpace.active(player);
                                    Quaternionf localRotation = modelSpace ? EffectSpace.rotation() : null;
                                    Vector3f worldForward = RenderHelper.inverseViewRotation()
                                            .transform(new Vector3f(0.0F, 0.0F, -1.0F));
                                    Vector3f worldUp = RenderHelper.inverseViewRotation()
                                            .transform(new Vector3f(0.0F, 1.0F, 0.0F));
                                    Vector3f worldRight = RenderHelper.inverseViewRotation()
                                            .transform(new Vector3f(1.0F, 0.0F, 0.0F));
                                    if (worldForward.lengthSquared() < 0.5F) {
                                        worldForward = new Vector3f(camera.forwardVector());
                                        worldUp = new Vector3f(camera.upVector());
                                        worldRight = new Vector3f(camera.leftVector()).negate();
                                    }

                                    worldForward.normalize();
                                    worldUp.normalize();
                                    worldRight.normalize();
                                    float viewDot = worldForward.dot(camera.forwardVector());
                                    boolean perspectivePass = Math.abs(FabricClientBridge.lastProjectionMatrix()
                                                    .m11())
                                            > 0.3F;
                                    if (viewDot >= 0.9F || perspectivePass) {
                                        float stampPartial = frame.partialTick().getGameTimeDeltaPartialTick(false);
                                        long frameStamp =
                                                mc.level.getGameTime() * 2000L + (long) (stampPartial * 1000.0F);
                                        // Game time stops while paused, so every paused frame has the same stamp.
                                        if (mc.isPaused() || frameStamp != lastDrawnFrameStamp) {
                                            lastDrawnFrameStamp = frameStamp;
                                            Vec3 frameCamPos;
                                            Vec3 frameOrigin;
                                            Vec3 frameNormal;
                                            Vec3 frameRight;
                                            Vec3 frameUp;
                                            Vector3f camForward;
                                            Vector3f camUp;
                                            Vector3f camRight;
                                            if (modelSpace) {
                                                frameCamPos =
                                                        EffectSpace.toLocal(localRotation, camPos.subtract(playerPos));
                                                frameOrigin = Vec3.ZERO;
                                                frameNormal = new Vec3(0.0, 1.0, 0.0);
                                                frameRight = new Vec3(1.0, 0.0, 0.0);
                                                frameUp = new Vec3(0.0, 0.0, 1.0);
                                                camForward = toVector(EffectSpace.toLocal(
                                                        localRotation,
                                                        new Vec3(worldForward.x, worldForward.y, worldForward.z)));
                                                camUp = toVector(EffectSpace.toLocal(
                                                        localRotation, new Vec3(worldUp.x, worldUp.y, worldUp.z)));
                                                camRight = toVector(EffectSpace.toLocal(
                                                        localRotation,
                                                        new Vec3(worldRight.x, worldRight.y, worldRight.z)));
                                            } else {
                                                Vec3 motion = player.getDeltaMovement();
                                                Vec3 head = motion.lengthSqr() > 1.0E-4
                                                        ? motion.normalize()
                                                        : player.getLookAngle().normalize();
                                                Vec3 helper = Math.abs(head.y) > 0.95
                                                        ? new Vec3(1.0, 0.0, 0.0)
                                                        : new Vec3(0.0, 1.0, 0.0);
                                                Vec3 right = head.cross(helper);
                                                if (right.lengthSqr() < 1.0E-6) {
                                                    right = new Vec3(1.0, 0.0, 0.0);
                                                }

                                                right = right.normalize();
                                                Vec3 up = head.cross(right).normalize();
                                                frameCamPos = Vec3.ZERO;
                                                frameOrigin = playerPos.subtract(camPos);
                                                frameNormal = head;
                                                frameRight = right;
                                                frameUp = up;
                                                camForward = worldForward;
                                                camUp = worldUp;
                                                camRight = worldRight;
                                            }

                                            if (modelSpace) {
                                                Quaternionf anchorDelta = modelAnchorDelta(camRight, camUp, camForward);
                                                if (anchorDelta != null) {
                                                    frameRight = rotateVec(frameRight, anchorDelta);
                                                    frameNormal = rotateVec(frameNormal, anchorDelta);
                                                    frameUp = rotateVec(frameUp, anchorDelta);
                                                }
                                            }

                                            Vec3 afterburnerOffset = EffectOffsets.raw("afterburner");
                                            Vec3 plumeOrigin = frameOrigin
                                                    .add(frameRight.scale(afterburnerOffset.x))
                                                    .add(frameNormal.scale(afterburnerOffset.y))
                                                    .add(frameUp.scale(afterburnerOffset.z));
                                            float worldLight = worldLight(Minecraft.getInstance(), player);
                                            float timeOfDay = (float)
                                                    (((mc.level.getDefaultClockTime() + partial) % 24000.0) / 24000.0);
                                            double sunAngle = timeOfDay * 3.141592653589793 * 2.0;
                                            Vec3 sunWorld = new Vec3(
                                                            Math.sin(sunAngle), Math.max(Math.cos(sunAngle), 0.22), 0.0)
                                                    .normalize();
                                            Vec3 skyWorld = new Vec3(0.0, 1.0, 0.0);
                                            if (modelSpace) {
                                                passLightDir = EffectSpace.toLocal(localRotation, sunWorld);
                                                passSkyDir = EffectSpace.toLocal(localRotation, skyWorld);
                                            } else {
                                                passLightDir = sunWorld;
                                                passSkyDir = skyWorld;
                                            }

                                            Vec3 packOffset = EffectOffsets.raw("thruster");
                                            Vec3 bodySpine = frameOrigin
                                                    .add(frameRight.scale(packOffset.x))
                                                    .add(frameNormal.scale(packOffset.y))
                                                    .add(frameUp.scale(packOffset.z - 0.16));
                                            Vec3 bodyHip = bodySpine.add(frameNormal.scale(-0.2));
                                            Vec3 bodyChest = bodySpine.add(frameNormal.scale(0.55));
                                            Vec3 legFoot = bodySpine.add(frameNormal.scale(-1.1));
                                            Vec3 legKnee = bodySpine.add(frameNormal.scale(-0.2));
                                            try {
                                                passDepthView = MachRender.copyMainDepth();
                                                bodyDepthScreenW = Math.max(
                                                        1, mc.getWindow().getWidth());
                                                bodyDepthScreenH = Math.max(
                                                        1, mc.getWindow().getHeight());
                                                boolean terrainBlocked = ContrailRenderer.lineOfSightBlocked(
                                                        mc, camPos, player.getEyePosition(partial));
                                                if (!terrainBlocked
                                                        && reveal > 0.01
                                                        && thrusterSolidVerts > 0
                                                        && !WornPack.drew(player.getId())) {
                                                    Vec3 thrusterOffset = EffectOffsets.raw("thruster");
                                                    Vec3 thrusterOrigin = frameOrigin
                                                            .add(frameRight.scale(thrusterOffset.x))
                                                            .add(frameNormal.scale(thrusterOffset.y))
                                                            .add(frameUp.scale(thrusterOffset.z));
                                                    drawThruster(
                                                            frameCamPos,
                                                            thrusterOrigin,
                                                            frameNormal.scale(-1.0),
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time,
                                                            worldLight,
                                                            bodyHip,
                                                            bodyChest,
                                                            legFoot,
                                                            legKnee);
                                                }

                                                if (!terrainBlocked && plume > 0.01) {
                                                    double halfSpacing = EffectOffsets.spacing("afterburner") * 0.5;
                                                    Vec3 sideOffset = frameRight.scale(halfSpacing);
                                                    drawPlume(
                                                            frameCamPos,
                                                            plumeOrigin.subtract(sideOffset),
                                                            frameNormal.scale(-1.0),
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time,
                                                            bodyHip,
                                                            bodyChest,
                                                            legFoot,
                                                            legKnee,
                                                            plume);
                                                    drawPlume(
                                                            frameCamPos,
                                                            plumeOrigin.add(sideOffset),
                                                            frameNormal.scale(-1.0),
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time,
                                                            bodyHip,
                                                            bodyChest,
                                                            legFoot,
                                                            legKnee,
                                                            plume);
                                                }

                                                if (!terrainBlocked && draw > 0.01) {
                                                    drawCircle(
                                                            frameCamPos,
                                                            plumeOrigin,
                                                            frameNormal,
                                                            frameRight,
                                                            frameUp,
                                                            camForward,
                                                            camUp,
                                                            camRight,
                                                            time);
                                                }
                                            } finally {
                                                passDepthView = null;
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void putVec4(float[] buf, int offset, float x, float y, float z, float w) {
        buf[offset] = x;
        buf[offset + 1] = y;
        buf[offset + 2] = z;
        buf[offset + 3] = w;
    }

    private static void putColor(float[] buf, int offset, Vector3f c) {
        buf[offset] = c.x;
        buf[offset + 1] = c.y;
        buf[offset + 2] = c.z;
        buf[offset + 3] = 0.0F;
    }

    private static void drawCircle(
            Vec3 camPos,
            Vec3 origin,
            Vec3 normal,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time) {
        double radius = 0.14 * (0.82 + 0.18 * draw);
        float spin = (float) (time * 0.018);
        float intensity = (float) (draw * (0.85 + 0.15 * Math.sin(time * 0.12)));
        MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, Minecraft.getInstance());
        float[] ubo = new float[32];
        putVec4(ubo, 0, (float) camPos.x, (float) camPos.y, (float) camPos.z, basis.tanHalfFov());
        putVec4(ubo, 4, basis.right().x, basis.right().y, basis.right().z, basis.aspect());
        putVec4(ubo, 8, basis.up().x, basis.up().y, basis.up().z, (float) radius);
        putVec4(ubo, 12, basis.forward().x, basis.forward().y, basis.forward().z, (float) draw);
        putVec4(ubo, 16, (float) origin.x, (float) origin.y, (float) origin.z, spin);
        putVec4(ubo, 20, (float) normal.x, (float) normal.y, (float) normal.z, (float) (0.14 * Math.pow(plume, 1.5)));
        putVec4(ubo, 24, (float) right.x, (float) right.y, (float) right.z, intensity);
        putVec4(ubo, 28, (float) up.x, (float) up.y, (float) up.z, (float) (time * 0.05));
        MachRender.drawFullscreenOverlay(
                "Superflight AB Circle", CIRCLE_PIPELINE, "AbCircleParams", MachRender.packFloats(ubo));
    }

    private static Vector3f hexColor(String hex) {
        try {
            int rgb = Integer.parseInt(hex.substring(1), 16);
            return new Vector3f((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F);
        } catch (RuntimeException error) {
            LOG.trace("invalid hex color, using white: {}", error.toString());
            return new Vector3f(1.0F, 1.0F, 1.0F);
        }
    }

    private static void drawPlume(
            Vec3 camPos,
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time,
            Vec3 bodyA,
            Vec3 bodyB,
            Vec3 legA,
            Vec3 legB,
            double throttle) {
        double length = 3.0938000679016113 * (0.38 + 0.62 * throttle) * EffectOffsets.length("afterburner");
        drawPlume(
                camPos,
                origin,
                axis,
                right,
                up,
                camForward,
                camUp,
                camRight,
                time,
                bodyA,
                bodyB,
                legA,
                legB,
                length,
                throttle);
    }

    /** The same plume at a worn pack's nozzle, at its own length. Origin and axes are relative to the camera. */
    static void drawNozzleFlame(
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            double time,
            double length,
            double strength,
            @Nullable GpuTextureView sceneDepth) {
        Minecraft mc = Minecraft.getInstance();
        MachRender.CameraBasis basis = MachRender.stageCameraBasis(mc);
        passDepthView = sceneDepth;
        bodyDepthScreenW = Math.max(1, mc.getWindow().getWidth());
        bodyDepthScreenH = Math.max(1, mc.getWindow().getHeight());
        try {
            drawPlume(
                    Vec3.ZERO,
                    origin,
                    axis,
                    right,
                    up,
                    basis.forward(),
                    basis.up(),
                    basis.right(),
                    time,
                    Vec3.ZERO,
                    Vec3.ZERO,
                    Vec3.ZERO,
                    Vec3.ZERO,
                    length,
                    strength);
        } finally {
            passDepthView = null;
        }
    }

    private static void drawPlume(
            Vec3 camPos,
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time,
            Vec3 bodyA,
            Vec3 bodyB,
            Vec3 legA,
            Vec3 legB,
            double length,
            double throttle) {
        if (EffectOffsets.visible("afterburner") || EffectEditMode.isEditing("afterburner")) {
            double nozzleRadius = 0.28125 * EffectOffsets.scale("afterburner");
            double radiusMouth = nozzleRadius;
            double radiusTip = nozzleRadius * 0.16640044748783112;
            double rnLimit = 1.0 + Math.max(0.0, 0.05);
            rnLimit = Math.max(rnLimit, 2.3499999940395355);
            rnLimit = Math.max(rnLimit, 2.200199980545044);
            rnLimit = Math.max(rnLimit, 1.2799999713897705);
            rnLimit = Math.max(rnLimit, 1.0439999990165234);
            rnLimit = Math.max(rnLimit, Math.max(1.1700000286102294, 0.6695000074605145));
            double radiusMax = Math.max(radiusMouth, radiusTip) * rnLimit + 0.3;
            float intensity = (float) (Math.pow(throttle, 1.35)
                    * (0.9 + 0.1 * Math.sin(time * 0.35))
                    * (1.0 + 0.2 * smoothStep(0.55, 1.0, throttle)));
            Minecraft mc = Minecraft.getInstance();
            MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, mc);
            float[] ubo = new float[200];
            FabricClientBridge.lastProjectionMatrix().get(ubo, 0);
            putVec4(ubo, 16, (float) camPos.x, (float) camPos.y, (float) camPos.z, basis.tanHalfFov());
            putVec4(ubo, 20, basis.right().x, basis.right().y, basis.right().z, basis.aspect());
            putVec4(
                    ubo,
                    24,
                    basis.up().x,
                    basis.up().y,
                    basis.up().z,
                    Math.max(1, mc.getWindow().getHeight()));
            putVec4(ubo, 28, basis.forward().x, basis.forward().y, basis.forward().z, 40.0F);
            putVec4(ubo, 32, bodyDepthScreenW, bodyDepthScreenH, passDepthView != null ? 1.0F : 0.0F, 0.0F);
            putVec4(ubo, 36, (float) bodyA.x, (float) bodyA.y, (float) bodyA.z, (float) length);
            putVec4(ubo, 40, (float) bodyB.x, (float) bodyB.y, (float) bodyB.z, (float) radiusMax);
            putVec4(ubo, 44, (float) legA.x, (float) legA.y, (float) legA.z, (float) throttle);
            putVec4(ubo, 48, (float) legB.x, (float) legB.y, (float) legB.z, intensity);
            putVec4(ubo, 52, (float) origin.x, (float) origin.y, (float) origin.z, (float) (time * 0.05));
            putVec4(ubo, 56, (float) axis.x, (float) axis.y, (float) axis.z, 0.0F);
            putVec4(ubo, 60, (float) right.x, (float) right.y, (float) right.z, 0.0F);
            putVec4(ubo, 64, (float) up.x, (float) up.y, (float) up.z, 0.0F);
            putVec4(ubo, 68, (float) radiusMouth, (float) radiusTip, 1.0F, 5.0F);
            putVec4(ubo, 72, 10.0F, 2.25F, 40.0F, 1.0F);
            putVec4(ubo, 76, -0.67F, 1.32F, 13.5F, 0.25F);
            putVec4(ubo, 80, 0.0F, 0.0F, 0.05F, 0.35F);
            putVec4(ubo, 84, 0.2F, 0.05F, 0.95F, 0.4F);
            putVec4(ubo, 88, 17.5F, 46.0F, 0.48F, 2.65F);
            putVec4(ubo, 92, 1.9F, 2.05F, 0.85F, 0.67F);
            putVec4(ubo, 96, 8.0F, 0.0F, 1.5F, -0.0625F);
            putVec4(ubo, 100, 31.0F, 0.11F, 0.08F, 0.94F);
            putVec4(ubo, 104, 5.25F, 0.02016129F, 2.25F, 1.0F);
            putVec4(ubo, 108, 0.7F, 59.0F, 3.75F, 3.2F);
            putVec4(ubo, 112, 0.26F, 0.31F, 1.14F, 1.0F);
            putVec4(ubo, 116, 0.8F, 0.0F, 5.4F, 3.9F);
            putVec4(ubo, 120, 2.35F, 0.63F, 1.28F, 0.0F);
            putVec4(ubo, 124, 0.17F, 0.3F, 0.47F, 10.3F);
            putVec4(ubo, 128, 0.35F, 1.0F, 1.0F, 1.0F);
            putVec4(ubo, 132, 1.0F, 1.0F, 0.0F, 0.0F);
            putVec4(ubo, 136, 0.02F, 0.16F, 0.5F, 1.07F);
            float shakeScale = (float) (0.3 + 0.7 * throttle);
            putVec4(ubo, 140, 2.2F, 0.0094F * shakeScale, 60.0F, 0.19F * shakeScale);
            putVec4(ubo, 144, 0.0F, 0.9F, 2.12F, 0.0F);
            putVec4(ubo, 148, 1.17F, 0.01F, 10.0F, 86.5F);
            putVec4(ubo, 152, 0.45F, 1.0F, 0.0F, 0.0F);
            putVec4(ubo, 156, 65.0F, 0.43F, 0.204F, 0.3563F);
            putVec4(ubo, 160, 1.2F, 8.0F, 25.5F, 1.9F);
            putVec4(ubo, 164, 0.9F, 1.0F, -0.2812F, 0.35F);
            if (remoteOverdrivePalette) {
                putColor(ubo, 168, hexColor("#ffd8a8"));
                putColor(ubo, 172, hexColor("#ff7a33"));
                putColor(ubo, 176, hexColor("#fff8e8"));
                putColor(ubo, 180, hexColor("#ff4d1a"));
                putColor(ubo, 184, hexColor("#fff2d0"));
                putColor(ubo, 188, hexColor("#ff9a4d"));
                putColor(ubo, 192, hexColor("#ff5522"));
                putColor(ubo, 196, hexColor("#ffb070"));
            } else {
                putColor(ubo, 168, hexColor("#ffb8b8"));
                putColor(ubo, 172, hexColor("#80aaff"));
                putColor(ubo, 176, hexColor("#ffffff"));
                putColor(ubo, 180, hexColor("#ff8b4d"));
                putColor(ubo, 184, hexColor("#ffffff"));
                putColor(ubo, 188, hexColor("#99b8ff"));
                putColor(ubo, 192, hexColor("#c76bff"));
                putColor(ubo, 196, hexColor("#ff7070"));
            }

            MachRender.drawFullscreenDepthOverlay(
                    "Superflight AB Plume",
                    PLUME_PIPELINE,
                    "AbPlumeParams",
                    MachRender.packFloats(ubo),
                    "uDepthTex",
                    passDepthView);
        }
    }

    private static Vector3f toVector(Vec3 vector) {
        return new Vector3f((float) vector.x, (float) vector.y, (float) vector.z);
    }

    private static double smoothStep(double edge0, double edge1, double value) {
        double t = Math.max(0.0, Math.min(1.0, (value - edge0) / (edge1 - edge0)));
        return t * t * (3.0 - 2.0 * t);
    }

    private static boolean ensureInitialized() {
        if (initialized) {
            return true;
        }

        if (failed) {
            return false;
        }

        try {
            buildThrusterMesh();
            initialized = true;
            return true;
        } catch (Throwable error) {
            // Mesh setup can fail in arbitrary ways and must disable the pass.
            failed = true;
            LOG.error("afterburner passes failed", error);
            return false;
        }
    }

    /** Vertex data of the textured pack, twelve floats per vertex, or null when the mesh file could not be read. */
    static float @Nullable [] packMesh() {
        return ensureInitialized() && thrusterMeshTextured ? thrusterSolidCpu : null;
    }

    /** Box outlines of the same pack, two vertices per edge, or null when the mesh file could not be read. */
    static float @Nullable [] packEdges() {
        return ensureInitialized() && thrusterMeshTextured ? thrusterWireCpu : null;
    }

    public static boolean jetpackVisualsEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.JETPACK_ENABLED.get();
    }

    static boolean plumesEnabled() {
        return !FxConfig.SPEC.isLoaded() || FxConfig.ENABLE_SHOCKWAVES.get();
    }

    public static float plumeStrength() {
        return (float) plume;
    }

    public static float revealStrength() {
        return (float) reveal;
    }

    public static void setRemoteSceneDepth(int texture, int width, int height) {
        remoteSceneDepth = texture;
        remoteSceneWidth = Math.max(1, width);
        remoteSceneHeight = Math.max(1, height);
    }

    public static void setRemoteSceneDepthView(@Nullable GpuTextureView view) {
        remoteDepthView = view;
    }

    public static boolean beginRemotePass() {
        if (remotePassActive) {
            return true;
        }

        if (!ensureInitialized()) {
            return false;
        }

        remotePassActive = true;
        return true;
    }

    public static void endRemotePass() {
        if (remotePassActive) {
            remotePassActive = false;
            remoteOverdrivePalette = false;
        }
    }

    public static boolean drawRemoteFx(
            Minecraft mc,
            Vec3 camPos,
            double px,
            double py,
            double pz,
            Quaternionf attitude,
            float plumeStrength,
            float revealStrength,
            float mach,
            boolean overdrive,
            Vector3f worldForward,
            Vector3f worldUp,
            Vector3f worldRight,
            double time) {
        if (mc.level == null || attitude == null) {
            return false;
        }

        if (plumeStrength < 0.01F && revealStrength < 0.01F) {
            return false;
        }

        if (!ensureInitialized()) {
            return false;
        }

        Quaternionf rot = new Quaternionf(attitude)
                .mul(new Quaternionf().rotationY(3.1415927F))
                .mul(new Quaternionf().rotationX((float) Math.toRadians(-90.0)));
        Quaternionf inv = new Quaternionf(rot).conjugate();
        Vec3 camRel = new Vec3(camPos.x - px, camPos.y - py, camPos.z - pz);
        Vec3 frameCamPos = rotateVec(camRel, inv);
        Vec3 frameOrigin = Vec3.ZERO;
        Vec3 frameNormal = new Vec3(0.0, 1.0, 0.0);
        Vec3 frameRight = new Vec3(1.0, 0.0, 0.0);
        Vec3 frameUp = new Vec3(0.0, 0.0, 1.0);
        Vector3f camForward = toVector(rotateVec(new Vec3(worldForward.x, worldForward.y, worldForward.z), inv));
        Vector3f camUp = toVector(rotateVec(new Vec3(worldUp.x, worldUp.y, worldUp.z), inv));
        Vector3f camRight = toVector(rotateVec(new Vec3(worldRight.x, worldRight.y, worldRight.z), inv));
        Vec3 afterburnerOffset = EffectOffsets.raw("afterburner");
        Vec3 plumeOrigin = frameOrigin
                .add(frameRight.scale(afterburnerOffset.x))
                .add(frameNormal.scale(afterburnerOffset.y))
                .add(frameUp.scale(afterburnerOffset.z));
        Vec3 packOffset = EffectOffsets.raw("thruster");
        Vec3 thrusterOrigin = frameOrigin
                .add(frameRight.scale(packOffset.x))
                .add(frameNormal.scale(packOffset.y))
                .add(frameUp.scale(packOffset.z));
        Vec3 bodySpine = frameOrigin
                .add(frameRight.scale(packOffset.x))
                .add(frameNormal.scale(packOffset.y))
                .add(frameUp.scale(packOffset.z - 0.16));
        Vec3 bodyHip = bodySpine.add(frameNormal.scale(-0.2));
        Vec3 bodyChest = bodySpine.add(frameNormal.scale(0.55));
        Vec3 legFoot = bodySpine.add(frameNormal.scale(-1.1));
        Vec3 legKnee = bodySpine.add(frameNormal.scale(-0.2));
        float light = 0.92F;
        float partialTick = (float) (time - mc.level.getGameTime());
        double sunAngle =
                (((mc.level.getDefaultClockTime() + partialTick) % 24000.0) / 24000.0) * 3.141592653589793 * 2.0;
        Vec3 sunWorld = new Vec3(Math.sin(sunAngle), Math.max(Math.cos(sunAngle), 0.22), 0.0).normalize();
        double savedPlume = plume;
        double savedReveal = reveal;
        double savedScale = thrusterScale;
        GpuTextureView savedDepthView = passDepthView;
        int savedScreenW = bodyDepthScreenW;
        int savedScreenH = bodyDepthScreenH;
        double savedMach = passMach;
        Vec3 savedLightDir = passLightDir;
        Vec3 savedSkyDir = passSkyDir;
        boolean savedPalette = remoteOverdrivePalette;

        try {
            plume = plumeStrength;
            reveal = overdrive ? 0.0 : revealStrength;
            thrusterScale = EffectOffsets.scale("thruster");
            passDepthView = remoteDepthView;
            if (remoteDepthView != null) {
                bodyDepthScreenW = remoteSceneWidth;
                bodyDepthScreenH = remoteSceneHeight;
            }

            passMach = mach;
            passLightDir = rotateVec(sunWorld, inv);
            passSkyDir = rotateVec(new Vec3(0.0, 1.0, 0.0), inv);
            remoteOverdrivePalette = overdrive;
            if (reveal > 0.01 && thrusterSolidVerts > 0) {
                drawThruster(
                        frameCamPos,
                        thrusterOrigin,
                        frameNormal.scale(-1.0),
                        frameRight,
                        frameUp,
                        camForward,
                        camUp,
                        camRight,
                        time,
                        light,
                        bodyHip,
                        bodyChest,
                        legFoot,
                        legKnee);
            }

            double effectivePlume = overdrive ? 1.0 : plume;
            plume = effectivePlume;
            if (effectivePlume > 0.01) {
                double halfSpacing = EffectOffsets.spacing("afterburner") * 0.5;
                Vec3 sideOffset = frameRight.scale(halfSpacing);
                drawPlume(
                        frameCamPos,
                        plumeOrigin.subtract(sideOffset),
                        frameNormal.scale(-1.0),
                        frameRight,
                        frameUp,
                        camForward,
                        camUp,
                        camRight,
                        time,
                        bodyHip,
                        bodyChest,
                        legFoot,
                        legKnee,
                        effectivePlume);
                drawPlume(
                        frameCamPos,
                        plumeOrigin.add(sideOffset),
                        frameNormal.scale(-1.0),
                        frameRight,
                        frameUp,
                        camForward,
                        camUp,
                        camRight,
                        time,
                        bodyHip,
                        bodyChest,
                        legFoot,
                        legKnee,
                        effectivePlume);
            }

            return true;
        } finally {
            plume = savedPlume;
            reveal = savedReveal;
            thrusterScale = savedScale;
            passDepthView = savedDepthView;
            bodyDepthScreenW = savedScreenW;
            bodyDepthScreenH = savedScreenH;
            passMach = savedMach;
            passLightDir = savedLightDir;
            passSkyDir = savedSkyDir;
            remoteOverdrivePalette = savedPalette;
        }
    }

    public static void onBoostKeyPress() {
        boostSequence = true;
        boostFired = false;
        boostSequenceTicks = 0;
        boostBurstDelayTicks = 0;
        boostFlameTicks = 0;
    }

    private static void fireBoostBurst() {
        if (!boostFired) {
            boostFired = true;
            boostSequenceTicks = 0;
            reveal = 1.0;
            plume = 1.0;
            boostFlameTicks = 14;
            ClientFxHandler.triggerBoostBoom();
            ThrusterEngineAudio.boostBurst();
        }
    }

    private static float thrusterGain() {
        if (!FxConfig.SPEC.isLoaded()) {
            return 1.0F;
        } else {
            return !FxConfig.ENABLE_SOUND.get()
                    ? 0.0F
                    : (float) (FxConfig.JETPACK_BUILD_VOLUME.get() * FxConfig.MASTER_VOLUME.get());
        }
    }

    static void playBuildSound() {
        playThrusterSound(ModSounds.THRUSTER_DEPLOY, 0.9F * thrusterGain(), 1.0F);
    }

    private static void playThrusterSound(SoundEvent event, float volume, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && event != null) {
            if (FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_SOUND.get()) {
                EffectEditMode.playSound(
                        mc.getSoundManager(),
                        new SimpleSoundInstance(
                                event.location(),
                                SoundSource.PLAYERS,
                                volume,
                                pitch,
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

    private static void buildThrusterMesh() {
        float[] solid = null;
        float[] wire = null;

        try (InputStream in = AfterburnerFx.class.getResourceAsStream("/assets/superflight/effect/jetpack_mesh.txt")) {
            if (in != null) {
                ArrayList<Float> sv = new ArrayList<>(16384);
                ArrayList<Float> wv = new ArrayList<>(16384);
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

                String line;
                while ((line = reader.readLine()) != null) {
                    String text = line.trim();
                    if (!text.isEmpty() && text.charAt(0) != '#') {
                        String[] parts = text.split("\\s+");
                        if (text.charAt(0) == 'v' && parts.length >= 13) {
                            for (int i = 1; i <= 12; i++) {
                                sv.add(Float.parseFloat(parts[i]));
                            }
                        } else if (text.charAt(0) == 'e' && parts.length >= 7) {
                            for (int i = 1; i <= 6; i++) {
                                wv.add(Float.parseFloat(parts[i]));
                            }
                        }
                    }
                }

                if (sv.size() >= 36 && sv.size() % 36 == 0 && wv.size() >= 6) {
                    solid = new float[sv.size()];

                    for (int i = 0; i < solid.length; i++) {
                        solid[i] = sv.get(i);
                    }

                    wire = new float[wv.size()];

                    for (int i = 0; i < wire.length; i++) {
                        wire[i] = wv.get(i);
                    }
                }
            }
        } catch (IOException | RuntimeException error) {
            LOG.debug("jetpack mesh load failed, using default boxes: {}", error.toString());
            solid = null;
            wire = null;
        }

        thrusterMeshTextured = solid != null;
        if (solid == null) {
            int boxes = THRUSTER_BOXES.length / 11;
            solid = new float[boxes * 36 * 12];
            wire = new float[boxes * 24 * 3];
            int sp = 0;
            int wp = 0;
            float[] px = new float[8];
            float[] py = new float[8];
            float[] pz = new float[8];
            int[][] faces =
                    new int[][] {{1, 5, 7, 3}, {0, 2, 6, 4}, {2, 3, 7, 6}, {0, 4, 5, 1}, {4, 6, 7, 5}, {0, 1, 3, 2}};
            float[][] normals = new float[][] {
                {1.0F, 0.0F, 0.0F},
                {-1.0F, 0.0F, 0.0F},
                {0.0F, 1.0F, 0.0F},
                {0.0F, -1.0F, 0.0F},
                {0.0F, 0.0F, 1.0F},
                {0.0F, 0.0F, -1.0F}
            };
            int[][] edges = new int[][] {
                {0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}
            };

            for (int b = 0; b < boxes; b++) {
                int o = b * 11;
                float x0 = THRUSTER_BOXES[o];
                float y0 = THRUSTER_BOXES[o + 1];
                float z0 = THRUSTER_BOXES[o + 2];
                float x1 = THRUSTER_BOXES[o + 3];
                float y1 = THRUSTER_BOXES[o + 4];
                float z1 = THRUSTER_BOXES[o + 5];
                double rot = Math.toRadians(THRUSTER_BOXES[o + 6]);
                float ox = THRUSTER_BOXES[o + 7];
                float oy = THRUSTER_BOXES[o + 8];
                float kind = THRUSTER_BOXES[o + 10];
                float ca = (float) Math.cos(rot);
                float sa = (float) Math.sin(rot);

                for (int i = 0; i < 8; i++) {
                    float x = (i & 1) != 0 ? x1 : x0;
                    float y = (i & 2) != 0 ? y1 : y0;
                    float z = (i & 4) != 0 ? z1 : z0;
                    float rx = x - ox;
                    float ry = y - oy;
                    px[i] = (ox + rx * ca - ry * sa) * 0.0625F;
                    py[i] = (oy + rx * sa + ry * ca) * 0.0625F;
                    pz[i] = z * 0.0625F;
                }

                for (int f = 0; f < 6; f++) {
                    float nx = normals[f][0];
                    float ny = normals[f][1];
                    float nz = normals[f][2];
                    float rnx = nx * ca - ny * sa;
                    float rny = nx * sa + ny * ca;
                    int[] q = faces[f];
                    int[] tri = new int[] {q[0], q[1], q[2], q[0], q[2], q[3]};

                    for (int t = 0; t < 6; t++) {
                        int ci = tri[t];
                        solid[sp++] = px[ci];
                        solid[sp++] = py[ci];
                        solid[sp++] = pz[ci];
                        solid[sp++] = rnx;
                        solid[sp++] = rny;
                        solid[sp++] = nz;
                        solid[sp++] = rnx;
                        solid[sp++] = rny;
                        solid[sp++] = nz;
                        solid[sp++] = 0.0F;
                        solid[sp++] = 0.0F;
                        solid[sp++] = kind;
                    }
                }

                for (int e = 0; e < 12; e++) {
                    for (int t = 0; t < 2; t++) {
                        int ci = edges[e][t];
                        wire[wp++] = px[ci];
                        wire[wp++] = py[ci];
                        wire[wp++] = pz[ci];
                    }
                }
            }

            thrusterSolidVerts = sp / 12;
            thrusterWireVerts = wp / 3;
        } else {
            thrusterSolidVerts = solid.length / 12;
            thrusterWireVerts = wire.length / 3;
        }

        thrusterSolidCpu = solid;
        thrusterSortedCpu = new float[solid.length];
        thrusterTriangles = thrusterSolidVerts / 3;
        thrusterWireCpu = new float[thrusterWireVerts * 12];
        for (int i = 0; i < thrusterWireVerts; i++) {
            int src = i * 3;
            int dst = i * 12;
            thrusterWireCpu[dst] = wire[src];
            thrusterWireCpu[dst + 1] = wire[src + 1];
            thrusterWireCpu[dst + 2] = wire[src + 2];
            thrusterWireCpu[dst + 4] = 1.0F;
            thrusterWireCpu[dst + 7] = 1.0F;
        }
    }

    private static Quaternionf modelAnchorDelta(Vector3f camRight, Vector3f camUp, Vector3f camForward) {
        if (!ModelAnchor.fresh()) {
            return null;
        }

        Matrix4f captured = ModelAnchor.matrix();
        Matrix3f model = new Matrix3f();

        for (int column = 0; column < 3; column++) {
            Vector3f axis = captured.getColumn(column, new Vector3f());
            if (axis.lengthSquared() < 1.0E-8F) {
                return null;
            }

            model.setColumn(column, axis.normalize());
        }

        Quaternionf modelRotation = new Quaternionf().setFromNormalized(model);
        Matrix3f expected = new Matrix3f();
        expected.setRow(0, new Vector3f(camRight));
        expected.setRow(1, new Vector3f(camUp));
        expected.setRow(2, new Vector3f(-camForward.x, -camForward.y, -camForward.z));
        Quaternionf expectedRotation = new Quaternionf().setFromNormalized(expected);
        Quaternionf deltaCamera = new Quaternionf(modelRotation).mul(new Quaternionf(expectedRotation).conjugate());
        float angle = Math.abs(deltaCamera.angle());
        if (angle > 3.141592653589793) {
            angle = (float) (6.283185307179586 - angle);
        }

        if (angle > MODEL_ANCHOR_LIMIT) {
            return null;
        } else {
            return new Quaternionf(expectedRotation)
                    .conjugate()
                    .mul(deltaCamera)
                    .mul(expectedRotation);
        }
    }

    private static Vec3 rotateVec(Vec3 vector, Quaternionf rotation) {
        Vector3f v = new Vector3f((float) vector.x, (float) vector.y, (float) vector.z);
        v.rotate(rotation);
        return new Vec3(v.x, v.y, v.z);
    }

    private static float worldLight(Minecraft mc, LocalPlayer player) {
        if (mc.level != null && player != null) {
            BlockPos pos = player.blockPosition();
            DimensionType type = mc.level.dimensionType();
            int block = mc.level.getBrightness(LightLayer.BLOCK, pos);
            int sky = mc.level.getBrightness(LightLayer.SKY, pos);
            float skyBrightness = Math.clamp(1.0F - mc.level.getSkyDarken() / 11.0F, 0.2F, 1.0F);
            float skyTerm = Lightmap.getBrightness(type, sky)
                    * (skyBrightness * 0.95F + 0.05F)
                    * (0.65F * skyBrightness + 0.35F);
            float blockTerm = Lightmap.getBrightness(type, block) * 1.35F;
            return Math.max(0.0F, Math.min(1.0F, (blockTerm + skyTerm) / 1.15F));
        } else {
            return 1.0F;
        }
    }

    public static void capturePilotDepth(Minecraft mc, float partial) {
        if (mc != null && mc.getWindow() != null) {
            bodyDepthScreenW = Math.max(1, mc.getWindow().getWidth());
            bodyDepthScreenH = Math.max(1, mc.getWindow().getHeight());
            pilotDepthReady = true;
        }
    }

    public static int pilotDepthWidth() {
        return bodyDepthScreenW;
    }

    public static int pilotDepthHeight() {
        return bodyDepthScreenH;
    }

    public static int peekPilotDepth() {
        return -1;
    }

    public static int takePilotDepth() {
        pilotDepthReady = false;
        return -1;
    }

    private static void drawThruster(
            Vec3 camPos,
            Vec3 origin,
            Vec3 axis,
            Vec3 right,
            Vec3 up,
            Vector3f camForward,
            Vector3f camUp,
            Vector3f camRight,
            double time,
            float worldLight,
            Vec3 bodyA,
            Vec3 bodyB,
            Vec3 legA,
            Vec3 legB) {
        if (EffectOffsets.visible("thruster") || EffectEditMode.isEditing("thruster")) {
            Minecraft mc = Minecraft.getInstance();
            MachRender.CameraBasis basis = MachRender.cameraBasis(camForward, camUp, camRight, mc);
            float[] ubo = new float[80];
            FabricClientBridge.lastProjectionMatrix().get(ubo, 0);
            putVec4(ubo, 16, (float) camPos.x, (float) camPos.y, (float) camPos.z, (float) thrusterScale);
            putVec4(ubo, 20, basis.right().x, basis.right().y, basis.right().z, (float) passMach);
            putVec4(ubo, 24, basis.up().x, basis.up().y, basis.up().z, (float) reveal);
            putVec4(ubo, 28, basis.forward().x, basis.forward().y, basis.forward().z, (float) (time * 0.05));
            putVec4(ubo, 32, (float) origin.x, (float) origin.y, (float) origin.z, worldLight);
            putVec4(ubo, 36, (float) right.x, (float) right.y, (float) right.z, thrusterMeshTextured ? 1.0F : 0.0F);
            putVec4(ubo, 40, (float) up.x, (float) up.y, (float) up.z, passDepthView != null ? 1.0F : 0.0F);
            putVec4(ubo, 44, (float) axis.x, (float) axis.y, (float) axis.z, 0.0F);
            putVec4(ubo, 48, (float) passLightDir.x, (float) passLightDir.y, (float) passLightDir.z, 0.0F);
            putVec4(ubo, 52, (float) passSkyDir.x, (float) passSkyDir.y, (float) passSkyDir.z, 0.0F);
            putVec4(ubo, 56, 1.0F, 1.0F, 1.0F, 0.0F);
            putVec4(ubo, 60, bodyDepthScreenW, bodyDepthScreenH, 0.0F, 0.0F);
            putVec4(ubo, 64, (float) bodyA.x, (float) bodyA.y, (float) bodyA.z, 0.0F);
            putVec4(ubo, 68, (float) bodyB.x, (float) bodyB.y, (float) bodyB.z, 0.0F);
            putVec4(ubo, 72, (float) legA.x, (float) legA.y, (float) legA.z, 0.0F);
            putVec4(ubo, 76, (float) legB.x, (float) legB.y, (float) legB.z, 0.0F);

            sortThrusterTriangles(camPos, camForward, origin, axis, right, up, thrusterScale);
            TextureHandle jetpackTex = mc.getTextureManager().getTexture(JETPACK_TEXTURE);
            GpuTextureView depthView = passDepthView != null ? passDepthView : MachRender.dummyTextureView();

            if (reveal < 0.999 && thrusterWireVerts > 0 && thrusterWireCpu != null) {
                ubo[47] = 1.0F;
                GpuBufferSlice wireUbo = MachRender.uploadUniform(MachRender.packFloats(ubo));
                GpuBufferSlice wireVbo = MachRender.uploadVertexFloats(thrusterWireCpu, thrusterWireVerts * 12);
                try (RenderPass pass = MachRender.openMainColorPass("Superflight AB Thruster Wire")) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(THRUSTER_WIRE_PIPELINE, pass.activeSubpass()));
                    pass.setUniform("AbThrusterParams", wireUbo);
                    pass.setUniform("uTex", jetpackTex.textureView(), MachRender.nearestClampSampler());
                    pass.setUniform("uDepthTex", depthView, MachRender.nearestClampSampler());
                    pass.setVertexBuffer(0, wireVbo);
                    pass.draw(thrusterWireVerts, 1, 0, 0);
                }
            }

            if (thrusterSolidVerts > 0 && thrusterSortedCpu != null) {
                ubo[47] = 0.0F;
                GpuBufferSlice solidUbo = MachRender.uploadUniform(MachRender.packFloats(ubo));
                GpuBufferSlice solidVbo = MachRender.uploadVertexFloats(thrusterSortedCpu, thrusterSolidVerts * 12);
                try (RenderPass pass = MachRender.openMainColorPass("Superflight AB Thruster Solid")) {
                    pass.setPipeline(RenderSystem.getCompiledPipeline(THRUSTER_SOLID_PIPELINE, pass.activeSubpass()));
                    pass.setUniform("AbThrusterParams", solidUbo);
                    pass.setUniform("uTex", jetpackTex.textureView(), MachRender.nearestClampSampler());
                    pass.setUniform("uDepthTex", depthView, MachRender.nearestClampSampler());
                    pass.setVertexBuffer(0, solidVbo);
                    pass.draw(thrusterSolidVerts, 1, 0, 0);
                }
            }
        }
    }

    private static void sortThrusterTriangles(
            Vec3 camPos, Vector3f camForward, Vec3 origin, Vec3 axis, Vec3 right, Vec3 up, double scale) {
        int triangles = thrusterTriangles;
        if (triangles > 0 && thrusterSolidCpu != null) {
            if (thrusterSortKeys.length != triangles) {
                thrusterSortKeys = new long[triangles];
            }

            if (thrusterSortedCpu == null || thrusterSortedCpu.length < thrusterSolidCpu.length) {
                thrusterSortedCpu = new float[thrusterSolidCpu.length];
            }

            for (int tri = 0; tri < triangles; tri++) {
                int base = tri * 36;
                double cx = (thrusterSolidCpu[base] + thrusterSolidCpu[base + 12] + thrusterSolidCpu[base + 24]) / 3.0;
                double cy =
                        (thrusterSolidCpu[base + 1] + thrusterSolidCpu[base + 13] + thrusterSolidCpu[base + 25]) / 3.0;
                double cz =
                        (thrusterSolidCpu[base + 2] + thrusterSolidCpu[base + 14] + thrusterSolidCpu[base + 26]) / 3.0;
                double wx = origin.x + scale * (right.x * cx + up.x * cy + axis.x * cz);
                double wy = origin.y + scale * (right.y * cx + up.y * cy + axis.y * cz);
                double wz = origin.z + scale * (right.z * cx + up.z * cy + axis.z * cz);
                double depth = (wx - camPos.x) * camForward.x
                        + (wy - camPos.y) * camForward.y
                        + (wz - camPos.z) * camForward.z;
                int bits = Float.floatToIntBits((float) (-depth));
                int sortable = bits ^ (bits >> 31 | -2147483648);
                thrusterSortKeys[tri] = (long) sortable << 12 | tri;
            }

            Arrays.sort(thrusterSortKeys);
            int write = 0;
            for (int i = 0; i < triangles; i++) {
                int tri = (int) (thrusterSortKeys[i] & 4095L);
                System.arraycopy(thrusterSolidCpu, tri * 36, thrusterSortedCpu, write, 36);
                write += 36;
            }
        }
    }
}
