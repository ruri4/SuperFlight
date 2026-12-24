package one.ruri.superflight.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.audio.RemoteFlightLoop;
import one.ruri.superflight.client.flight.ElytraPhysics;
import one.ruri.superflight.client.world.ClientNetwork;
import one.ruri.superflight.client.world.skip.TerrainProbe;
import one.ruri.superflight.config.client.EffectSettings;
import one.ruri.superflight.network.SamplePackets;

/** Manages the local player's contrail point ring buffer and outbound sample batches. */
public final class LocalTrail {
    private static final int MAX_POINTS = 8000;
    private static final double SAMPLE_SPACING = 2.0;
    private static final double MIN_SPEED = 1.2;
    private static final double TELEPORT_DIST = 512.0;
    private static final double MAX_INTERPOLATE_DIST = 448.0;
    private static final double MAX_INTERPOLATE_TICKS = 6.0;
    private static final double MAX_TRAIL_BLOCKS = 15000.0;
    static final double[] PX = new double[8000];
    static final double[] PY = new double[8000];
    static final double[] PZ = new double[8000];
    static final double[] BIRTH = new double[8000];
    static final double[] CUM = new double[8000];
    static final int[] SEED = new int[8000];
    static int head;
    static int count;
    private static int seedCounter = 324508639;
    private static double cumulative;
    static long tick;
    private static final float[] NET_PENDING = new float[6144];
    private static final double[] NET_PENDING_BIRTH = new double[2048];
    private static final float[] NET_AGES = new float[2048];
    static int netPendingCount;
    static boolean netCapturing;
    private static double netLastX;
    private static double netLastY;
    private static double netLastZ;
    private static boolean netHasLast;
    private static int previewTickCount;

    private LocalTrail() {}

    public static void reset() {
        head = 0;
        count = 0;
        cumulative = 0.0;
        ContrailDraw.rawVertexCount = 0;
        RemoteTrails.REMOTE_TRAILS.clear();
        RemotePilots.DRIVEN.clear();
        RemoteHeadSync.clear();
        ChargeOrbRenderer.resetRemoteAll();
        RemoteFlightLoop.stopAll();
        RemotePilotUpdates.headLoggedIds.clear();
        netPendingCount = 0;
        netHasLast = false;
    }

    static boolean shouldEmit(LocalPlayer player) {
        if (ElytraPhysics.wearingUnit(player) && player.isFallFlying()) {
            if (player.getDeltaMovement().length() < 1.2) {
                return false;
            }

            double altitude = radarAltitude(player);
            return altitude >= EffectSettings.CONTRAIL_MIN_ALTITUDE.get()
                    && altitude <= EffectSettings.CONTRAIL_MAX_ALTITUDE.get();
        } else {
            return false;
        }
    }

    private static double radarAltitude(LocalPlayer player) {
        return TerrainProbe.radarAltitude(player);
    }

    static Vec3 samplePoint(LocalPlayer player, float partialTicks) {
        Vec3 up = EffectAnchor.up(player);
        return player.getPosition(partialTicks).add(up.scale(0.45)).add(EffectOffsets.worldOffset(player, "contrail"));
    }

    static void appendSamples(LocalPlayer player, float partialTicks, double nowTicks) {
        Vec3 headPos = samplePoint(player, partialTicks);
        if (count == 0) {
            appendPoint(headPos.x, headPos.y, headPos.z, nowTicks);
        } else {
            int newest = (head - 1 + 8000) % 8000;
            double dx = headPos.x - PX[newest];
            double dy = headPos.y - PY[newest];
            double dz = headPos.z - PZ[newest];
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (nowTicks - BIRTH[newest] > 6.0) {
                appendPoint(headPos.x, headPos.y, headPos.z, nowTicks);
            } else if (dist > 512.0) {
                reset();
                appendPoint(headPos.x, headPos.y, headPos.z, nowTicks);
            } else if (!(dist < 2.0)) {
                if (dist > 448.0) {
                    appendPoint(headPos.x, headPos.y, headPos.z, nowTicks);
                } else {
                    int steps = (int) (dist / 2.0);
                    if (steps > 0) {
                        double lastBirth = BIRTH[newest];

                        for (int i = 1; i <= steps; i++) {
                            double f = i * 2.0 / dist;
                            double x = PX[newest] + dx * f;
                            double y = PY[newest] + dy * f;
                            double z = PZ[newest] + dz * f;
                            appendPoint(x, y, z, lastBirth + (nowTicks - lastBirth) * f);
                        }
                    }
                }
            }
        }
    }

    public static void previewTick(LocalPlayer player, double nowTicks) {
        if (player != null) {
            Vec3 axis = EffectAnchor.axis(player, player.getDeltaMovement());
            if (!(axis.lengthSqr() < 1.0E-6)) {
                axis = axis.normalize();
                double scale = Math.max(0.25, EffectOffsets.scale("contrail"));
                int points = (int) Math.max(8.0, 26.0 * scale);
                if (previewTickCount > points) {
                    previewTickCount = 0;
                    reset();
                }

                Vec3 base = player.getPosition(1.0F)
                        .add(EffectAnchor.up(player).scale(0.45))
                        .add(EffectOffsets.worldOffset(player, "contrail"));
                Vec3 point = base.subtract(axis.scale(previewTickCount * 1.5 * scale));
                appendPoint(point.x, point.y, point.z, nowTicks);
                previewTickCount++;
            }
        }
    }

    private static void appendPoint(double x, double y, double z, double birth) {
        int newest = (head - 1 + 8000) % 8000;
        double step = 0.0;
        if (count > 0) {
            double dx = x - PX[newest];
            double dy = y - PY[newest];
            double dz = z - PZ[newest];
            step = Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        if (count == 8000) {
            count = 7999;
        }

        cumulative += step;
        if (netCapturing && netPendingCount < NET_PENDING.length / 3) {
            boolean fresh = !netHasLast
                    || (x - netLastX) * (x - netLastX)
                                    + (y - netLastY) * (y - netLastY)
                                    + (z - netLastZ) * (z - netLastZ)
                            > 0.25;
            if (fresh) {
                int base = netPendingCount * 3;
                NET_PENDING[base] = (float) x;
                NET_PENDING[base + 1] = (float) y;
                NET_PENDING[base + 2] = (float) z;
                NET_PENDING_BIRTH[netPendingCount] = birth;
                netPendingCount++;
                netLastX = x;
                netLastY = y;
                netLastZ = z;
                netHasLast = true;
            }
        }

        PX[head] = x;
        PY[head] = y;
        PZ[head] = z;
        BIRTH[head] = birth;
        CUM[head] = cumulative;
        seedCounter += -1640531527;
        SEED[head] = seedCounter;
        head = (head + 1) % 8000;
        count++;
    }

    static double lifetimeSeconds() {
        return EffectSettings.CONTRAIL_LIFETIME_SECONDS.get();
    }

    static void prune(double nowTicks) {
        double lifetimeTicks = Math.max(20.0, lifetimeSeconds() * 20.0);

        while (count > 0) {
            int oldest = (head - count + 8000) % 8000;
            int newest = (head - 1 + 8000) % 8000;
            boolean tooOld = nowTicks - BIRTH[oldest] > lifetimeTicks;
            boolean tooLong = CUM[newest] - CUM[oldest] > 15000.0;
            if (!tooOld && !tooLong) {
                break;
            }

            count--;
        }
    }

    static int oldestIndex() {
        return (head - count + 8000) % 8000;
    }

    static void flushNetwork() {
        if (netPendingCount > 0) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.getConnection() != null && mc.player != null) {
                double newestBirth = NET_PENDING_BIRTH[netPendingCount - 1];

                for (int i = 0; i < netPendingCount; i++) {
                    NET_AGES[i] = (float) Math.max(0.0, newestBirth - NET_PENDING_BIRTH[i]);
                }

                ClientNetwork.sendToServer(new SamplePackets.C2SSamples(
                        netPendingCount, NET_PENDING, NET_AGES, newestBirth, (float) lifetimeSeconds()));
                netPendingCount = 0;
            } else {
                netPendingCount = 0;
                netHasLast = false;
            }
        }
    }
}
