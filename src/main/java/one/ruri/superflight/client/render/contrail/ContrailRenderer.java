package one.ruri.superflight.client.render.contrail;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import one.ruri.superflight.client.render.HangWatchdog;
import one.ruri.superflight.client.render.TerrainSight;
import one.ruri.superflight.client.render.effect.EffectEditMode;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.gpu.LevelRenderFrame;
import one.ruri.superflight.client.render.meteor.RawMeteorRenderer;
import one.ruri.superflight.client.render.remote.*;
import one.ruri.superflight.client.ui.panel.ControlPanelScreen;
import one.ruri.superflight.config.client.EffectSettings;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ContrailRenderer {

    static double frameRightX;
    static double frameRightY;
    static double frameRightZ;
    static double frameUpX;
    static double frameUpY;
    static double frameUpZ;
    private static final Matrix4f CAPTURE_VIEW = new Matrix4f();
    private static final Matrix4f CAPTURE_PROJECTION = new Matrix4f();
    static final float[] VIEW_FLOATS = new float[16];
    static final float[] PROJECTION_FLOATS = new float[16];
    static int frameWidth;
    static int frameHeight;
    static boolean frameOccludeTerrain;

    public static void onClientTick() {
        LocalTrail.tick++;
        HangWatchdog.lastClientTickMs = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            LocalTrail.reset();
        } else {
            LocalHeadSender.sendHeadIfDue(mc);
            if (LocalTrail.tick % 2L == 0L) {
                LocalTrail.flushNetwork();
            }

            if (LocalTrail.tick % 200L == 0L && mc.getConnection() != null && mc.level != null) {
                RemoteSyncLog.syncLog("state online="
                        + mc.getConnection().getOnlinePlayers().size()
                        + " levelPlayers=" + mc.level.players().size()
                        + " unit=" + (ElytraPhysics.wearingUnit(mc.player) ? 1 : 0) + " fall="
                        + (mc.player.isFallFlying() ? 1 : 0)
                        + " y=" + String.format("%.0f", mc.player.getY()) + " driven=" + RemotePilots.DRIVEN.size());
            }

            RemotePilotSounds.tickRemoteChargeOrbs();
            RemotePilotRenderer.tickRemotePoseStates();
            RemotePilotSounds.tickRemoteFlightSounds();
            RemotePassBooms.tick();
            RemotePilots.pruneDriven();
        }
    }

    public static void onLevelUnload(Level level) {
        if (level.isClientSide()) {
            LocalTrail.reset();
        }
    }

    public static void onRenderAfterEntities(LevelRenderFrame frame) {
        if (!ControlPanelScreen.isOpen()) {
            if (frame != null) {
                if (!EffectOffsets.visible("contrail") && !EffectEditMode.isEditing("contrail")) {
                    if (LocalTrail.count > 0
                            || !RemoteTrails.REMOTE_TRAILS.isEmpty()
                            || !RemotePilots.DRIVEN.isEmpty()) {
                        LocalTrail.reset();
                    }
                } else {
                    Minecraft mc = Minecraft.getInstance();
                    LocalPlayer player = mc.player;
                    if (player == null || mc.level == null) {
                        LocalTrail.reset();
                    } else if (!EffectSettings.ENABLE_CONTRAIL.get()) {
                        if (LocalTrail.count > 0) {
                            LocalTrail.reset();
                        }
                    } else {
                        float partialTicks = frame.partialTick().getGameTimeDeltaPartialTick(false);
                        double nowTicks = (double) mc.level.getGameTime() + partialTicks;
                        boolean emitting = LocalTrail.shouldEmit(player) && !RawMeteorRenderer.odMeteorActive();
                        if (emitting) {
                            LocalTrail.netCapturing = true;
                            LocalTrail.appendSamples(player, partialTicks, nowTicks);
                            LocalTrail.netCapturing = false;
                            if (LocalTrail.netPendingCount >= 600) {
                                LocalTrail.flushNetwork();
                            }
                        }

                        LocalTrail.prune(nowTicks);
                        if (LocalTrail.count < 1
                                && RemoteTrails.REMOTE_TRAILS.isEmpty()
                                && RemotePilots.DRIVEN.isEmpty()) {
                            ContrailDraw.rawVertexCount = 0;
                        } else {
                            buildFrame(mc, frame, player, partialTicks, nowTicks, emitting);
                            if (!frame.drivenModelsInline()) {
                                RemotePilotRenderer.renderDrivenModels(mc, frame);
                            }
                        }
                    }
                }
            }
        }
    }

    public static void onRenderAfterLevel(LevelRenderFrame frame) {
        if (frame != null) {
            int vertices = ContrailDraw.rawVertexCount;
            ContrailDraw.rawVertexCount = 0;
            if (vertices > 0) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null) {
                    ContrailDraw.drawRaw(mc, vertices);
                }
            }
        }
    }

    public static void onRenderHotbarPost(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        ContrailDraw.pendingRawVertices = 0;
    }

    private static void buildFrame(
            Minecraft mc,
            LevelRenderFrame frame,
            LocalPlayer player,
            float partialTicks,
            double nowTicks,
            boolean emitting) {
        double lifetime = Math.max(1.0, LocalTrail.lifetimeSeconds());
        double widthScale = EffectSettings.CONTRAIL_WIDTH_SCALE.get() * EffectOffsets.scale("contrail");
        double startGap = Math.max(0.0, EffectSettings.CONTRAIL_START_GAP.get());
        int oldest = 0;
        int newest = 0;
        double headCum = 0.0;
        if (LocalTrail.count > 0) {
            oldest = LocalTrail.oldestIndex();
            newest = (LocalTrail.head - 1 + 8000) % 8000;
            headCum = LocalTrail.CUM[newest];
            if (emitting) {
                Vec3 hp = LocalTrail.samplePoint(player, partialTicks);
                double dx = hp.x - LocalTrail.PX[newest];
                double dy = hp.y - LocalTrail.PY[newest];
                double dz = hp.z - LocalTrail.PZ[newest];
                headCum += Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
        }

        Vec3 camera = frame.camera().position();
        double camX = camera.x;
        double camY = camera.y;
        double camZ = camera.z;
        Vector3f look = new Vector3f(frame.camera().forwardVector());
        Quaternionf camRot = new Quaternionf(frame.camera().rotation());
        Vector3f right = camRot.transform(new Vector3f(1.0F, 0.0F, 0.0F));
        Vector3f up = camRot.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        frameRightX = right.x;
        frameRightY = right.y;
        frameRightZ = right.z;
        frameUpX = up.x;
        frameUpY = up.y;
        frameUpZ = up.z;
        CAPTURE_VIEW.set(new Matrix4f().rotation(new Quaternionf(camRot).conjugate()));
        Matrix4f levelProjection = frame.projectionMatrix();
        CAPTURE_PROJECTION.set(levelProjection);

        ContrailDraw.updateDepthRemap(mc);
        CAPTURE_VIEW.get(VIEW_FLOATS);
        CAPTURE_PROJECTION.get(PROJECTION_FLOATS);
        float skyBright = Math.clamp(1.0F - mc.level.getSkyDarken() / 11.0F, 0.2F, 1.0F);
        ContrailDraw.brightness = 0.3F + 0.7F * skyBright;
        double tanHalfFov = 1.0 / Math.max(0.05, levelProjection.m11());
        double pxPerBlockScale = mc.getWindow().getHeight() * 0.5 / tanHalfFov;
        frameWidth = mc.getWindow().getWidth();
        frameHeight = mc.getWindow().getHeight();
        frameOccludeTerrain = !ContrailDraw.gpuDepthActive && TerrainSight.isGroundViewer(mc, camX, camY, camZ);
        ContrailOccluders.collectModelOccluders(mc, camX, camY, camZ, pxPerBlockScale);
        ContrailPuffs.puffCount = 0;
        TerrainSight.dhQueryBudget = 1200;
        ContrailPuffs.occlusionHold = 0;
        ContrailPuffs.occlusionTick = 0;
        if (LocalTrail.count > 1) {
            ContrailPuffs.emitTrailPuffs(
                    mc,
                    mc.level,
                    camX,
                    camY,
                    camZ,
                    nowTicks,
                    lifetime,
                    startGap,
                    widthScale,
                    LocalTrail.PX,
                    LocalTrail.PY,
                    LocalTrail.PZ,
                    LocalTrail.BIRTH,
                    LocalTrail.CUM,
                    LocalTrail.SEED,
                    8000,
                    oldest,
                    LocalTrail.count,
                    headCum);
        }

        RemoteTrails.pruneRemoteTrails(nowTicks);
        double remoteNow = nowTicks - 1.5;

        for (RemoteTrails.RemoteTrail remote : RemoteTrails.REMOTE_TRAILS.values()) {
            if (remote.count >= 2 && ContrailPuffs.puffCount < 6000) {
                double remoteHeadCum = remote.headCumAt(remoteNow);
                if (!(remoteHeadCum < 0.0)) {
                    int remoteOldest = (remote.head - remote.count + 8000) % 8000;
                    double remoteLife = Math.max(lifetime, remote.lifetimeSeconds);
                    ContrailPuffs.emitTrailPuffs(
                            mc,
                            mc.level,
                            camX,
                            camY,
                            camZ,
                            remoteNow,
                            remoteLife,
                            startGap,
                            widthScale,
                            remote.px,
                            remote.py,
                            remote.pz,
                            remote.birth,
                            remote.cum,
                            remote.seed,
                            8000,
                            remoteOldest,
                            remote.count,
                            remoteHeadCum);
                }
            }
        }

        ContrailQuads.emitBillboards(camX, camY, camZ, look, pxPerBlockScale);
    }
}
