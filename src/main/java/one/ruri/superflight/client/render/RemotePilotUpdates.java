package one.ruri.superflight.client.render;

import com.mojang.authlib.GameProfile;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.EntitySharedFlags;
import org.joml.Quaternionf;
import org.slf4j.Logger;

/** Applies incoming remote player head updates to real or ghost entities. */
public final class RemotePilotUpdates {
    private static final Logger LOG = ModLog.forClass(RemotePilotUpdates.class);
    private static final double BODY_YAW_MIN_STEP = 0.05;
    static final Set<Integer> headLoggedIds = new HashSet<>();

    private RemotePilotUpdates() {}

    public static void applyRemoteHead(
            int senderId,
            UUID playerId,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            float qx,
            float qy,
            float qz,
            float qw,
            int flags,
            int fxFlags,
            int stage,
            float throttle,
            float plume,
            float reveal,
            float countdownProgress,
            float odElapsed,
            float odScale,
            float odCamDist) {
        try {
            applyRemoteHeadInternal(
                    senderId,
                    playerId,
                    x,
                    y,
                    z,
                    yaw,
                    pitch,
                    qx,
                    qy,
                    qz,
                    qw,
                    flags,
                    fxFlags,
                    stage,
                    throttle,
                    plume,
                    reveal,
                    countdownProgress,
                    odElapsed,
                    odScale,
                    odCamDist);
        } catch (RuntimeException error) {
            LOG.debug("remote head apply failed: {}", error.toString());
            RemoteSyncLog.syncLog(
                    "rx ERROR sender=" + senderId + " " + error.getClass().getSimpleName() + ": " + error.getMessage());
        }
    }

    private static void applyRemoteHeadInternal(
            int senderId,
            UUID playerId,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            float qx,
            float qy,
            float qz,
            float qw,
            int flags,
            int fxFlags,
            int stage,
            float throttle,
            float plume,
            float reveal,
            float countdownProgress,
            float odElapsed,
            float odScale,
            float odCamDist) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null
                && mc.player != null
                && senderId != mc.player.getId()
                && !playerId.equals(mc.player.getUUID())) {
            if (System.currentTimeMillis() - LocalHeadSender.syncLogLastMs > 1000L) {
                LocalHeadSender.syncLogLastMs = System.currentTimeMillis();
                RemoteSyncLog.syncLog("rx sender=" + senderId + " uuid=" + playerId + " driven="
                        + RemotePilots.DRIVEN.size() + " x=" + String.format("%.0f", x)
                        + " y=" + String.format("%.0f", y) + " z=" + String.format("%.0f", z)
                        + " own=" + (mc.player == null ? -1 : mc.player.getId()));
            }

            RemotePilot driven = RemotePilots.DRIVEN.get(senderId);
            if (driven != null && driven.isGhost) {
                Entity current = mc.level.getEntity(senderId);
                if (current != null && current != driven.entity) {
                    RemotePilots.DRIVEN.remove(senderId);
                    driven = null;
                }
            }

            if (driven != null && !driven.isGhost) {
                Entity current = mc.level.getEntity(senderId);
                if (current != driven.entity) {
                    driven = null;
                }
            }

            if (driven == null) {
                Entity real = mc.level.getEntity(senderId);
                if (real != null) {
                    driven = new RemotePilot(real, senderId, false, playerId);
                    RemotePilots.DRIVEN.put(senderId, driven);
                    if (headLoggedIds.add(senderId)) {
                        LOG.debug("contrail sync driving real entity {}", senderId);
                        RemoteSyncLog.syncLog(
                                "drive REAL sender=" + senderId + " uuid=" + playerId + " entity=" + senderId);
                    }
                } else {
                    GameProfile profile = null;
                    if (mc.getConnection() != null) {
                        PlayerInfo info = mc.getConnection().getPlayerInfo(playerId);
                        if (info != null) {
                            profile = info.getProfile();
                        }
                    }

                    if (profile == null) {
                        profile = new GameProfile(playerId, "Superflight");
                    }

                    RemotePlayer ghost;
                    try {
                        ghost = new RemotePlayer(mc.level, profile);
                    } catch (RuntimeException error) {
                        LOG.error("contrail ghost spawn failed", error);
                        return;
                    }

                    ghost.setId(senderId);
                    ghost.setNoGravity(true);
                    ghost.setPos(x, y, z);
                    ghost.xo = x;
                    ghost.yo = y;
                    ghost.zo = z;
                    ghost.setYRot(yaw);
                    ghost.xRotO = pitch;
                    ghost.setXRot(pitch);
                    boolean fallFlying = (flags & 2) != 0;
                    EntitySharedFlags.setFallFlying(ghost, fallFlying);
                    ghost.yBodyRot = yaw;
                    ghost.yBodyRotO = yaw;
                    ghost.yHeadRot = yaw;
                    ghost.yHeadRotO = yaw;
                    mc.level.addEntity(ghost);
                    RemoteHeadSync.mark(senderId);
                    driven = new RemotePilot(ghost, senderId, true, playerId);
                    RemotePilots.DRIVEN.put(senderId, driven);
                    if (headLoggedIds.add(senderId)) {
                        LOG.debug("contrail sync driving ghost {}", senderId);
                        RemoteSyncLog.syncLog("drive GHOST sender=" + senderId + " uuid=" + playerId + " id="
                                + ghost.getId() + " name=" + profile.name());
                    }
                }
            }

            Entity entity = driven.entity;
            long nowMs = System.currentTimeMillis();
            driven.pushPose(x, y, z, nowMs);
            if (driven.hasMotion) {
                driven.prevX = driven.curX;
                driven.prevY = driven.curY;
                driven.prevZ = driven.curZ;
                driven.prevYaw = driven.curYaw;
                driven.prevMs = driven.curMs;
            } else {
                driven.prevX = x;
                driven.prevY = y;
                driven.prevZ = z;
                driven.prevYaw = yaw;
                driven.prevMs = nowMs;
                driven.hasMotion = true;
            }

            if (driven.hasMotion && driven.prevMs > 0L && nowMs > driven.prevMs + 20L) {
                double dt = (nowMs - driven.prevMs) / 1000.0;
                if (dt < 1.5) {
                    double vx = (x - driven.prevX) / dt;
                    double vy = (y - driven.prevY) / dt;
                    double vz = (z - driven.prevZ) / dt;
                    if (vx * vx + vy * vy + vz * vz > 9000000.0) {
                        driven.fxVelX = 0.0F;
                        driven.fxVelY = 0.0F;
                        driven.fxVelZ = 0.0F;
                    } else {
                        float k = (float) Math.min(0.6, dt * 8.0);
                        driven.fxVelX = driven.fxVelX + ((float) vx * k - driven.fxVelX * k);
                        driven.fxVelY = driven.fxVelY + ((float) vy * k - driven.fxVelY * k);
                        driven.fxVelZ = driven.fxVelZ + ((float) vz * k - driven.fxVelZ * k);
                    }
                }
            }

            driven.curX = x;
            driven.curY = y;
            driven.curZ = z;
            driven.curYaw = yaw;
            driven.curMs = nowMs;
            if (driven.hasMotion && driven.prevMs > 0L) {
                double dt = (nowMs - driven.prevMs) / 1000.0;
                double stepX = x - driven.prevX;
                double stepZ = z - driven.prevZ;
                double step = Math.sqrt(stepX * stepX + stepZ * stepZ);
                if (dt > 0.0 && step > 0.05 && step / dt < 3000.0) {
                    driven.moveDirYaw = (float) (Math.toDegrees(Math.atan2(stepZ, stepX)) - 90.0);
                    driven.moveDirMs = nowMs;
                }
            }

            entity.xo = entity.getX();
            entity.yo = entity.getY();
            entity.zo = entity.getZ();
            entity.yRotO = entity.getYRot();
            entity.xRotO = entity.getXRot();
            entity.setPos(x, y, z);
            entity.setYRot(yaw);
            entity.setXRot(pitch);
            EntitySharedFlags.setFallFlying(entity, (flags & 2) != 0);
            driven.flags = flags;
            if ((flags & 1) != 0) {
                Quaternionf attitude = new Quaternionf(qx, qy, qz, qw);
                if (attitude.lengthSquared() > 1.0E-6F) {
                    attitude.normalize();
                    if (driven.hasAttitude) {
                        driven.prevAttitude.set(driven.curAttitude);
                        driven.prevAttitudeMs = driven.curAttitudeMs;
                    } else {
                        driven.prevAttitude.set(attitude);
                        driven.prevAttitudeMs = System.currentTimeMillis();
                        driven.hasAttitude = true;
                    }

                    driven.curAttitude.set(attitude);
                    driven.curAttitudeMs = System.currentTimeMillis();
                }
            }

            driven.attitudeFlag = (flags & 1) != 0;
            driven.attitudeFreshMs = System.currentTimeMillis();
            driven.fxFlags = fxFlags;
            driven.fxStage = stage;
            driven.fxThrottle = throttle;
            driven.fxPlume = plume;
            driven.fxReveal = reveal;
            driven.fxCountdownProgress = countdownProgress;
            driven.fxOdElapsed = odElapsed >= 0.0F ? odElapsed : -1.0F;
            driven.fxOdScale = odScale;
            driven.fxOdCamDist = odCamDist;
            if (odElapsed >= 0.0F || (fxFlags & 4) != 0) {
                driven.trackOdPath(x, y + 0.35, z);
            }

            driven.fxFreshMs = driven.attitudeFreshMs;
            RemoteHeadSync.mark(senderId);
            driven.lastMs = System.currentTimeMillis();
        }
    }
}
