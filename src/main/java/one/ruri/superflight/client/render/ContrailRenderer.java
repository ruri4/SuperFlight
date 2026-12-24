package one.ruri.superflight.client.render;

import java.util.Arrays;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.ui.ControlPanelScreen;
import one.ruri.superflight.config.client.EffectSettings;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ContrailRenderer {
    private static final double MIN_HALF_PIXEL = 1.15;
    private static final double REMOTE_RENDER_DELAY_TICKS = 1.5;
    private static double frameRightX;
    private static double frameRightY;
    private static double frameRightZ;
    private static double frameUpX;
    private static double frameUpY;
    private static double frameUpZ;
    private static final Matrix4f CAPTURE_VIEW = new Matrix4f();
    private static final Matrix4f CAPTURE_PROJECTION = new Matrix4f();
    static final float[] VIEW_FLOATS = new float[16];
    static final float[] PROJECTION_FLOATS = new float[16];
    static int frameWidth;
    static int frameHeight;
    static boolean frameOccludeTerrain;
    private static float projectionNear = 0.05F;
    private static float projectionFar = 1000.0F;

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
        float p22 = levelProjection.m22();
        float p32 = levelProjection.m32();
        if (Math.abs(p22 - 1.0F) > 1.0E-4F && Math.abs(p22 + 1.0F) > 1.0E-4F) {
            projectionNear = p32 / (p22 - 1.0F);
            projectionFar = p32 / (p22 + 1.0F);
        }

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

        for (int i = 0; i < ContrailPuffs.puffCount; i++) {
            double dx = ContrailPuffs.PUFF_X[i] - camX;
            double dy = ContrailPuffs.PUFF_Y[i] - camY;
            double dz = ContrailPuffs.PUFF_Z[i] - camZ;
            float dist2 = (float) Math.min(3.4028234663852886E38, dx * dx + dy * dy + dz * dz);
            ContrailPuffs.PUFF_SORT[i] = (long) Float.floatToIntBits(dist2) << 32 | i & 4294967295L;
        }

        Arrays.sort(ContrailPuffs.PUFF_SORT, 0, ContrailPuffs.puffCount);
        int write = 0;

        for (int s = ContrailPuffs.puffCount - 1; s >= 0 && write + 42 <= ContrailDraw.RAW.length; s--) {
            int i = (int) (ContrailPuffs.PUFF_SORT[s] & 4294967295L);
            double relX = ContrailPuffs.PUFF_X[i] - camX;
            double relY = ContrailPuffs.PUFF_Y[i] - camY;
            double relZ = ContrailPuffs.PUFF_Z[i] - camZ;
            double zView = relX * look.x + relY * look.y + relZ * look.z;
            if (!(zView < 0.75)) {
                ContrailDraw.mul4(VIEW_FLOATS, relX, relY, relZ, 1.0, ContrailDraw.SCRATCH_A);
                ContrailDraw.mul4(
                        PROJECTION_FLOATS,
                        ContrailDraw.SCRATCH_A[0],
                        ContrailDraw.SCRATCH_A[1],
                        ContrailDraw.SCRATCH_A[2],
                        ContrailDraw.SCRATCH_A[3],
                        ContrailDraw.SCRATCH_B);
                if (!(ContrailDraw.SCRATCH_B[3] <= 0.1)) {
                    double ndcX = ContrailDraw.SCRATCH_B[0] / ContrailDraw.SCRATCH_B[3];
                    double ndcY = ContrailDraw.SCRATCH_B[1] / ContrailDraw.SCRATCH_B[3];
                    double screenX = (ndcX * 0.5 + 0.5) * frameWidth;
                    double screenY = (0.5 - ndcY * 0.5) * frameHeight;
                    if (!(ndcX < -1.35) && !(ndcX > 1.35) && !(ndcY < -1.35) && !(ndcY > 1.35)) {
                        double half = ContrailPuffs.PUFF_HALF[i];
                        double minHalf = 1.15 * zView / pxPerBlockScale;
                        if (half < minHalf) {
                            half = minHalf;
                        }

                        boolean behindModel = false;
                        double puffDist = Math.sqrt(relX * relX + relY * relY + relZ * relZ);

                        for (int o = 0; o < ContrailOccluders.occluderCount; o++) {
                            if (!(puffDist <= ContrailOccluders.OCC_Z[o] + 0.5)) {
                                double halfW = Math.min(600.0, ContrailOccluders.OCC_R[o] * 0.6);
                                double halfH = ContrailOccluders.OCC_R[o];
                                double puffPx = half * pxPerBlockScale / Math.max(1.0, puffDist);
                                if (Math.abs(screenX - ContrailOccluders.OCC_X[o]) + puffPx < halfW
                                        && Math.abs(screenY - ContrailOccluders.OCC_Y[o]) + puffPx < halfH) {
                                    behindModel = true;
                                    break;
                                }
                            }
                        }

                        if (!behindModel) {
                            int a = (int) (Math.min(1.0, ContrailPuffs.PUFF_ALPHA[i]) * 255.0);
                            if (a > 1) {
                                double cos = Math.cos(ContrailPuffs.PUFF_ROT[i]);
                                double sin = Math.sin(ContrailPuffs.PUFF_ROT[i]);
                                double ax = frameRightX * cos + frameUpX * sin;
                                double ay = frameRightY * cos + frameUpY * sin;
                                double az = frameRightZ * cos + frameUpZ * sin;
                                double bx = -frameRightX * sin + frameUpX * cos;
                                double by = -frameRightY * sin + frameUpY * cos;
                                double bz = -frameRightZ * sin + frameUpZ * cos;
                                double axs = ax * half;
                                double ays = ay * half;
                                double azs = az * half;
                                double bxs = bx * half;
                                double bys = by * half;
                                double bzs = bz * half;
                                double c0x = relX - axs - bxs;
                                double c0y = relY - ays - bys;
                                double c0z = relZ - azs - bzs;
                                double c1x = relX + axs - bxs;
                                double c1y = relY + ays - bys;
                                double c1z = relZ + azs - bzs;
                                double c2x = relX + axs + bxs;
                                double c2y = relY + ays + bys;
                                double c2z = relZ + azs + bzs;
                                double c3x = relX - axs + bxs;
                                double c3y = relY - ays + bys;
                                double c3z = relZ - azs + bzs;
                                float af = a / 255.0F;
                                write = ContrailDraw.pushRawVertex(write, c0x, c0y, c0z, 0.0F, 1.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c1x, c1y, c1z, 1.0F, 1.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c2x, c2y, c2z, 1.0F, 0.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c0x, c0y, c0z, 0.0F, 1.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c2x, c2y, c2z, 1.0F, 0.0F, af);
                                write = ContrailDraw.pushRawVertex(write, c3x, c3y, c3z, 0.0F, 0.0F, af);
                            }
                        }
                    }
                }
            }
        }

        ContrailDraw.rawVertexCount = write / 7;
    }
}
