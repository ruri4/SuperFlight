package one.ruri.superflight.client.render.remote;

import java.util.*;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.attitude.YsmModelPose;
import one.ruri.superflight.client.render.pack.WornPackJet;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Stores tracked remote pilots and exposes their synced poses and effect states. */
public final class RemotePilots {

    public static final Map<Integer, RemotePilot> DRIVEN = new HashMap<>();
    private static boolean trackedPoseLogged;

    private RemotePilots() {}

    public static boolean isRemoteHovering(Entity entity) {
        if (entity != null && !DRIVEN.isEmpty()) {
            RemotePilot driven = DRIVEN.get(entity.getId());
            return driven != null
                    && driven.entity == entity
                    && (driven.flags & 4) != 0
                    && System.currentTimeMillis() - driven.lastMs <= 500L;
        } else {
            return false;
        }
    }

    /** Smoothed velocity of a synced player in blocks per tick. */
    public static Vec3 remoteVelocity(Entity entity) {
        RemotePilot driven = DRIVEN.get(entity.getId());
        return driven != null && driven.entity == entity
                ? new Vec3(driven.fxVelX, driven.fxVelY, driven.fxVelZ).scale(0.05)
                : Vec3.ZERO;
    }

    /** Synced pack state of a remote player, or null when nothing recent has arrived. */
    public static @Nullable RemotePack remotePack(Entity entity) {
        RemotePilot driven = DRIVEN.get(entity.getId());
        if (driven == null || driven.entity != entity || System.currentTimeMillis() - driven.lastMs > 500L) {
            return null;
        }

        boolean powered = (driven.flags & 3) != 0 && (driven.fxFlags & 1) != 0;
        float throttle = Math.clamp(driven.fxThrottle, 0.0F, 1.0F);
        float overdrive = WornPackJet.Drive.NO_OVERDRIVE;
        if ((driven.fxFlags & 4) != 0) {
            overdrive = 1.0F;
        } else if ((driven.fxFlags & 8) != 0) {
            overdrive = driven.fxCountdownProgress > 0.0F ? Math.min(driven.fxCountdownProgress, 1.0F) : 0.0F;
        }

        WornPackJet.Drive drive = new WornPackJet.Drive(
                powered, driven.fxStage, throttle, driven.fxPlume, (float) remoteVelocity(entity).y, overdrive);
        return new RemotePack((driven.fxFlags & 16) != 0, driven.fxReveal, drive);
    }

    public record RemotePack(boolean enabled, float reveal, WornPackJet.Drive drive) {}

    public static float remoteLimbSwing(Entity entity) {
        if (entity != null && !DRIVEN.isEmpty()) {
            RemotePilot driven = DRIVEN.get(entity.getId());
            if (driven != null && driven.entity == entity && System.currentTimeMillis() - driven.lastMs <= 500L) {
                boolean fallFlying = (driven.flags & 2) != 0;
                if (fallFlying) {
                    return 0.0F;
                }

                boolean hovering = (driven.flags & 4) != 0;
                double horizontal =
                        Math.sqrt((double) driven.fxVelX * driven.fxVelX + (double) driven.fxVelZ * driven.fxVelZ)
                                / 20.0;
                float swing = (float) Math.min(1.0, horizontal * 4.0);
                if (!hovering) {
                    return swing;
                }

                return YsmModelPose.isYsmModelHandled() ? swing * 0.65F : 0.0F;
            } else {
                return -1.0F;
            }
        } else {
            return -1.0F;
        }
    }

    public static List<UUID> drivenPlayerIds() {
        if (DRIVEN.isEmpty()) {
            return new ArrayList<>();
        }

        List<UUID> ids = new ArrayList<>(DRIVEN.size());

        for (RemotePilot driven : DRIVEN.values()) {
            if (driven.playerId != null && RemoteHeadSync.isFresh(driven.id) && !driven.entity.isRemoved()) {
                ids.add(driven.playerId);
            }
        }

        return ids;
    }

    public static double[] smoothedPose(UUID playerId, long nowMs) {
        if (playerId != null && !DRIVEN.isEmpty()) {
            for (RemotePilot driven : DRIVEN.values()) {
                if (driven.playerId != null
                        && driven.playerId.equals(playerId)
                        && RemoteHeadSync.isFresh(driven.id)
                        && !driven.entity.isRemoved()) {
                    double[] pose = driven.poses.poseAt((double) (nowMs - 160L));
                    if (pose != null) {
                        return pose;
                    }

                    return new double[] {driven.entity.getX(), driven.entity.getY(), driven.entity.getZ()};
                }
            }

            return null;
        } else {
            return null;
        }
    }

    public static double[] trackedPose(UUID playerId) {
        if (playerId != null && !DRIVEN.isEmpty()) {
            for (RemotePilot driven : DRIVEN.values()) {
                if (driven.playerId != null
                        && driven.playerId.equals(playerId)
                        && RemoteHeadSync.isFresh(driven.id)
                        && !driven.entity.isRemoved()) {
                    if (!trackedPoseLogged) {
                        trackedPoseLogged = true;
                        RemoteSyncLog.syncLog("tracked pose override active for " + playerId);
                    }

                    return new double[] {driven.entity.getX(), driven.entity.getY(), driven.entity.getZ()};
                }
            }

            return null;
        } else {
            return null;
        }
    }

    public static void pruneDriven() {
        Minecraft mc = Minecraft.getInstance();
        if (!DRIVEN.isEmpty() && mc.level != null) {
            long now = System.currentTimeMillis();
            Iterator<Entry<Integer, RemotePilot>> iterator = DRIVEN.entrySet().iterator();

            while (iterator.hasNext()) {
                RemotePilot driven = iterator.next().getValue();
                if (now - driven.lastMs > 5000L) {
                    if (driven.isGhost) {
                        mc.level.removeEntity(driven.id, RemovalReason.DISCARDED);
                    }

                    iterator.remove();
                }
            }
        }
    }

    public static boolean isDrivingGhost() {
        if (DRIVEN.isEmpty()) {
            return false;
        }

        for (RemotePilot driven : DRIVEN.values()) {
            if (driven.isGhost && RemoteHeadSync.isFresh(driven.id)) {
                return true;
            }
        }

        return false;
    }

    public static float remoteOdCamDist(int ownerId) {
        RemotePilot driven = DRIVEN.get(ownerId);
        if (driven == null) {
            return 5.0F;
        } else {
            return driven.fxOdCamDist > 1.0E-4F ? driven.fxOdCamDist : 5.0F;
        }
    }

    public static Vec3 remoteChargeAnchor(int ownerId, float partialTicks) {
        RemotePilot driven = DRIVEN.get(ownerId);
        if (driven != null && !driven.entity.isRemoved() && RemoteHeadSync.isFresh(ownerId)) {
            long nowMs = System.currentTimeMillis();
            double[] pose = driven.renderPose(nowMs);
            Quaternionf attitude = driven.renderAttitude(nowMs);
            double fx;
            double fy;
            double fz;
            if (attitude != null) {
                Vector3f forward =
                        attitude.transform(new Vector3f(0.0F, 0.0F, 1.0F)).normalize();
                fx = forward.x;
                fy = forward.y;
                fz = forward.z;
            } else {
                double yaw = Math.toRadians(pose[3]);
                fx = -Math.sin(yaw);
                fy = 0.0;
                fz = Math.cos(yaw);
            }

            return new Vec3(pose[0] + fx, pose[1] + fy, pose[2] + fz);
        } else {
            return null;
        }
    }

    public static final class RemoteFxState {
        public int entityId;
        public UUID playerId;
        public int flags;
        public double x;
        public double y;
        public double z;
        public float yaw;
        public final Quaternionf attitude = new Quaternionf();
        public boolean hasAttitude;
        public int fxFlags;
        public int stage;
        public float throttle;
        public float plume;
        public float reveal;
        public double velX;
        public double velY;
        public double velZ;
        public double speed;
        public float rawPlume;
        public float rawReveal;
        public float countdownProgress;
        public float odElapsed;
        public float odScale;
        public float odCamDist;
        public float odRamp;
        public List<Vec3> odPath;
    }
}
