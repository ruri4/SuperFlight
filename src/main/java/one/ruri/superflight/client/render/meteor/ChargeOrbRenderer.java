package one.ruri.superflight.client.render.meteor;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.*;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.render.TerrainSight;
import one.ruri.superflight.client.render.effect.*;
import one.ruri.superflight.client.render.gpu.*;
import one.ruri.superflight.client.render.remote.RemotePilots;
import one.ruri.superflight.client.ui.panel.ControlPanelScreen;
import one.ruri.superflight.fabric.client.FabricClientBridge;
import org.joml.Matrix4f;
import org.slf4j.Logger;

public final class ChargeOrbRenderer {
    private static final Logger LOG = ModLog.forClass(ChargeOrbRenderer.class);
    private static final int MAX_ORBS = 12;
    private static final int MAX_TOTAL = 24;
    private static final int ORB_OFFSET = 20;
    private static final int ALPHA_OFFSET = ORB_OFFSET + MAX_TOTAL * 4;
    private static final int PARAM_FLOATS = ALPHA_OFFSET + MAX_TOTAL;
    private static final String UBO_NAME = "ChargeOrbParams";
    private static final BindGroupLayout UBO_LAYOUT = MachPipelines.uboLayout(UBO_NAME);
    private static final BindGroupLayout DEPTH_LAYOUT = MachPipelines.samplerLayout("uDepthTex");
    private static final RenderPipeline PIPELINE = MachPipelines.createFullscreenDepthOverlayPipeline(
            "charge_orb", "core/mach_charge_orb", UBO_LAYOUT, DEPTH_LAYOUT, MachPipelines.BLEND_ONE_ONE);
    private static boolean failed;
    private static final List<ChargeOrbRenderer.Orb> ORBS = new ArrayList<>();
    private static final Map<Integer, List<ChargeOrbRenderer.Orb>> REMOTE = new HashMap<>();

    public static void spawn(Vec3 offset, float durationSeconds, float startRadius, float strength) {
        ORBS.add(new ChargeOrbRenderer.Orb(
                offset, EffectClock.nanos(), Math.max(0.04F, durationSeconds), startRadius, strength));

        while (ORBS.size() > MAX_ORBS) {
            ORBS.remove(0);
        }
    }

    public static void reset() {
        ORBS.clear();
        REMOTE.clear();
    }

    public static void spawnRemote(int ownerId, float durationSeconds, float startRadius, float strength) {
        List<ChargeOrbRenderer.Orb> list = REMOTE.computeIfAbsent(ownerId, key -> new ArrayList<>());
        list.add(new ChargeOrbRenderer.Orb(
                Vec3.ZERO, EffectClock.nanos(), Math.max(0.04F, durationSeconds), startRadius, strength));

        while (list.size() > MAX_ORBS) {
            list.remove(0);
        }
    }

    public static void resetRemote(int ownerId) {
        REMOTE.remove(ownerId);
    }

    public static void resetRemoteAll() {
        REMOTE.clear();
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (ControlPanelScreen.isOpen() || failed) {
            return;
        }

        if (!EffectOffsets.visible("orb") && !EffectEditMode.isEditing("orb")) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        long nowNanos = EffectClock.nanos();
        ORBS.removeIf(orb -> (nowNanos - orb.bornNanos) / 1.0E9 > orb.duration);
        boolean anyRemote = false;

        for (List<ChargeOrbRenderer.Orb> list : REMOTE.values()) {
            list.removeIf(orb -> (nowNanos - orb.bornNanos) / 1.0E9 > orb.duration);
            if (!list.isEmpty()) {
                anyRemote = true;
            }
        }

        if (ORBS.isEmpty() && !anyRemote) {
            return;
        }

        RenderSystem.assertOnRenderThread();
        try {
            render(mc, player, frame, nowNanos);
        } catch (Throwable error) {
            // Render failures must not abort frame rendering, and failed skips later passes.
            failed = true;
            LOG.error("charge orb shader failed", error);
        }
    }

    private static void render(Minecraft mc, LocalPlayer player, LevelRenderFrame frame, long nowNanos) {
        Vec3 body = EffectAnchor.chargeAnchor(player, frame.partialTick().getGameTimeDeltaPartialTick(false));
        Vec3 camPos = mc.gameRenderer.mainCamera().position();
        int count = Math.min(ORBS.size(), MAX_TOTAL);
        float[] orbs = new float[MAX_TOTAL * 4];
        float[] alphas = new float[MAX_TOTAL];

        for (int i = 0; i < count; i++) {
            ChargeOrbRenderer.Orb orb = ORBS.get(i);
            double age = (nowNanos - orb.bornNanos) / 1.0E9;
            float progress = (float) Math.min(1.0, age / orb.duration);
            Vec3 centre = body.add(EffectAnchor.modelLocal(player, orb.offset.x, orb.offset.y, orb.offset.z));
            float radius = orb.startRadius * (float) EffectOffsets.scale("orb") * (1.0F - progress * progress);
            float fadeOut = progress > 0.85F ? Math.max(0.0F, (1.0F - progress) / 0.15F) : 1.0F;
            alphas[i] = orb.strength * (0.35F + 0.65F * progress) * fadeOut;
            orbs[i * 4] = (float) (centre.x - camPos.x);
            orbs[i * 4 + 1] = (float) (centre.y - camPos.y);
            orbs[i * 4 + 2] = (float) (centre.z - camPos.z);
            orbs[i * 4 + 3] = radius;
        }

        for (Entry<Integer, List<ChargeOrbRenderer.Orb>> entry : REMOTE.entrySet()) {
            if (count >= MAX_TOTAL) {
                break;
            }

            Vec3 anchor = RemotePilots.remoteChargeAnchor(
                    entry.getKey(), frame.partialTick().getGameTimeDeltaPartialTick(false));
            if (anchor != null && !TerrainSight.lineOfSightBlocked(mc, camPos, anchor)) {
                double camDistance = anchor.distanceTo(camPos);
                if (!(camDistance > 100000.0)) {
                    double reference = Math.max(2.0, RemotePilots.remoteOdCamDist(entry.getKey()));
                    float gain = (float) Math.max(1.0, Math.min(10.0, camDistance / reference));

                    for (ChargeOrbRenderer.Orb orb : entry.getValue()) {
                        if (count >= MAX_TOTAL) {
                            break;
                        }

                        double age = (nowNanos - orb.bornNanos) / 1.0E9;
                        float progress = (float) Math.min(1.0, age / orb.duration);
                        float radius = orb.startRadius * (1.0F - progress * progress) * gain;
                        float fadeOut = progress > 0.85F ? Math.max(0.0F, (1.0F - progress) / 0.15F) : 1.0F;
                        alphas[count] = orb.strength * (0.35F + 0.65F * progress) * fadeOut;
                        orbs[count * 4] = (float) (anchor.x - camPos.x);
                        orbs[count * 4 + 1] = (float) (anchor.y - camPos.y);
                        orbs[count * 4 + 2] = (float) (anchor.z - camPos.z);
                        orbs[count * 4 + 3] = radius;
                        count++;
                    }
                }
            }
        }

        if (count == 0) {
            return;
        }

        GpuTextureView depthCopy = SceneCopies.copyMainDepth();
        int sceneW = depthCopy != null ? depthCopy.getWidth(0) : 1;
        int sceneH = depthCopy != null ? depthCopy.getHeight(0) : 1;
        Matrix4f projection = FabricClientBridge.lastProjectionMatrix();
        MachRender.CameraBasis basis = MachRender.stageCameraBasis(mc);

        float[] buf = new float[PARAM_FLOATS];
        // Orb centres are camera-relative, so the camera position stays zero.
        buf[3] = count;
        buf[4] = basis.right().x;
        buf[5] = basis.right().y;
        buf[6] = basis.right().z;
        buf[7] = basis.tanHalfFov();
        buf[8] = basis.up().x;
        buf[9] = basis.up().y;
        buf[10] = basis.up().z;
        buf[11] = basis.aspect();
        buf[12] = basis.forward().x;
        buf[13] = basis.forward().y;
        buf[14] = basis.forward().z;
        buf[15] = depthCopy != null ? 1.0F : 0.0F;
        buf[16] = sceneW;
        buf[17] = sceneH;
        buf[18] = projection.m22();
        buf[19] = projection.m32();
        System.arraycopy(orbs, 0, buf, ORB_OFFSET, MAX_TOTAL * 4);
        System.arraycopy(alphas, 0, buf, ALPHA_OFFSET, MAX_TOTAL);

        MachRender.drawFullscreenDepthOverlay(
                "Superflight ChargeOrb", PIPELINE, UBO_NAME, GpuUploads.packFloats(buf), "uDepthTex", depthCopy);
    }

    private static final class Orb {
        final Vec3 offset;
        final long bornNanos;
        final float duration;
        final float startRadius;
        final float strength;

        Orb(Vec3 offset, long bornNanos, float duration, float startRadius, float strength) {
            this.offset = offset;
            this.bornNanos = bornNanos;
            this.duration = duration;
            this.startRadius = startRadius;
            this.strength = strength;
        }
    }
}
