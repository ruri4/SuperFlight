package one.ruri.superflight.client.render.remote;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.*;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.TerrainSight;
import one.ruri.superflight.client.render.gpu.LevelRenderFrame;
import one.ruri.superflight.client.render.gpu.SceneCopies;
import one.ruri.superflight.client.render.meteor.OdMeteorFx;
import one.ruri.superflight.client.render.pack.WornPack;
import one.ruri.superflight.client.ui.panel.ControlPanelScreen;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class RemoteFxRenderer {
    private static final List<RemotePilots.RemoteFxState> STATES = new ArrayList<>();
    private static long lastFrameNanos;
    private static volatile long lastEffectMs;
    private static final List<RemotePilots.RemoteFxState> NEAR = new ArrayList<>();

    public static boolean remoteEffectsRecent() {
        return System.currentTimeMillis() - lastEffectMs < 150L;
    }

    public static void acceptFxEvent(
            int senderId,
            int type,
            double x,
            double y,
            double z,
            float ax,
            float ay,
            float az,
            float a,
            float b,
            float c) {
        if (type == 1) {
            RemoteFxOverlayPass.acceptVapour(x, y, z, a, b, c);
        }
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null && mc.player != null && mc.options != null) {
                    long nowMs = System.currentTimeMillis();
                    RemoteFxOverlayPass.pruneVapours(nowMs);
                    long frameNanos = System.nanoTime();
                    float frameDt = lastFrameNanos == 0L
                            ? 0.016F
                            : Math.min(0.12F, Math.max(0.001F, (float) (frameNanos - lastFrameNanos) / 1.0E9F));
                    lastFrameNanos = frameNanos;
                    RemoteFxCollector.collectRemoteFx(STATES, frameDt);
                    if (!STATES.isEmpty() || RemoteFxOverlayPass.hasVapours()) {
                        GpuTextureView depthCopy = SceneCopies.copyMainDepth();
                        int depthWidth = depthCopy != null
                                ? depthCopy.getWidth(0)
                                : Math.max(1, mc.getWindow().getWidth());
                        int depthHeight = depthCopy != null
                                ? depthCopy.getHeight(0)
                                : Math.max(1, mc.getWindow().getHeight());
                        RemoteAfterburner.setRemoteSceneDepth(0, depthWidth, depthHeight);
                        RemoteAfterburner.setRemoteSceneDepthView(depthCopy);
                        Camera camera = mc.gameRenderer.mainCamera();
                        Vec3 camPos = camera.position();
                        double time = (float) mc.level.getGameTime()
                                + frame.partialTick().getGameTimeDeltaPartialTick(false);
                        NEAR.clear();

                        for (RemotePilots.RemoteFxState state : STATES) {
                            if (NEAR.size() >= 8) {
                                break;
                            }

                            double dx = state.x - camPos.x;
                            double dy = state.y - camPos.y;
                            double dz = state.z - camPos.z;
                            if (dx * dx + dy * dy + dz * dz <= 102400.0) {
                                NEAR.add(state);
                            }
                        }

                        if (!NEAR.isEmpty() && RemoteAfterburner.beginRemotePass()) {
                            Vector3f worldForward = new Vector3f(camera.forwardVector());
                            Vector3f worldUp = new Vector3f(camera.upVector());
                            Vector3f worldRight = new Vector3f(camera.leftVector()).negate();

                            try {
                                for (RemotePilots.RemoteFxState state : NEAR) {
                                    if ((state.fxFlags & 1) != 0 && state.hasAttitude) {
                                        boolean meteor = (state.fxFlags & 4) != 0 && OdMeteorFx.shown();
                                        float plume = Math.max(0.0F, Math.min(1.0F, state.plume));
                                        float reveal = WornPack.drew(state.entityId)
                                                ? 0.0F
                                                : Math.max(0.0F, Math.min(1.0F, state.reveal));
                                        if (!meteor
                                                && (!(plume < 0.01F) || !(reveal < 0.01F))
                                                && !TerrainSight.lineOfSightBlocked(
                                                        mc, camPos, new Vec3(state.x, state.y, state.z))) {
                                            RemoteAfterburner.drawRemoteFx(
                                                    mc,
                                                    camPos,
                                                    state.x,
                                                    state.y,
                                                    state.z,
                                                    new Quaternionf(state.attitude),
                                                    plume,
                                                    reveal,
                                                    1.5F,
                                                    false,
                                                    worldForward,
                                                    worldUp,
                                                    worldRight,
                                                    time);
                                        }
                                    }
                                }
                            } finally {
                                RemoteAfterburner.endRemotePass();
                            }
                        }

                        RemoteFxOdPass.render(mc, camPos, frameDt, depthCopy, depthWidth, depthHeight, STATES);
                        if (RemoteFxOverlayPass.render(
                                mc, frame, camera, camPos, time, nowMs, depthCopy, depthWidth, depthHeight, STATES)) {
                            lastEffectMs = nowMs;
                        }
                    }
                } else {
                    RemoteFxOverlayPass.clearVapours();
                }
            }
        }
    }
}
