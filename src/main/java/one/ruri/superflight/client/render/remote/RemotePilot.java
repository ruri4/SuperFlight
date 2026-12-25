package one.ruri.superflight.client.render.remote;

import java.util.ArrayList;
import java.util.UUID;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.model.HoverPose;
import org.joml.Quaternionf;

/** Tracks interpolated pose, attitude, and flight state for a synced remote player. */
public final class RemotePilot {

    public final Entity entity;
    public final int id;
    final boolean isGhost;
    final UUID playerId;
    long lastMs;
    double prevX;
    double prevY;
    double prevZ;
    double curX;
    double curY;
    double curZ;
    float prevYaw;
    float curYaw;
    long prevMs;
    long curMs;
    boolean hasMotion;
    final Quaternionf prevAttitude = new Quaternionf();
    final Quaternionf curAttitude = new Quaternionf();
    long prevAttitudeMs;
    long curAttitudeMs;
    boolean hasAttitude;
    boolean attitudeFlag;
    long attitudeFreshMs;
    float poseRamp;
    boolean customPosePath;
    int fxFlags;
    int flags;
    int fxStage;
    float fxThrottle;
    float fxPlume;
    float fxReveal;
    float fxCountdownProgress;
    float fxOdElapsed;
    float fxOdScale;
    float fxOdCamDist;
    float odRamp;
    final ArrayList<Vec3> odPath = new ArrayList<>();
    int chargeOrbCooldown;
    boolean passSeen;
    double passLastClosing;
    long lastBoomMs;
    float fxVelX;
    float fxVelY;
    float fxVelZ;
    float bodyYaw;
    boolean bodyYawReady;
    float moveDirYaw;
    long moveDirMs;
    float renderPlume;
    float renderReveal;
    float renderThrottle;
    long fxFreshMs;
    final RemotePoseHistory poses = new RemotePoseHistory();

    RemotePilot(Entity entity, int id, boolean isGhost, UUID playerId) {
        this.entity = entity;
        this.id = id;
        this.isGhost = isGhost;
        this.playerId = playerId;
        this.lastMs = System.currentTimeMillis();
    }

    Quaternionf sampleAttitude(float bodyYaw, float frameDtSeconds) {
        long now = System.currentTimeMillis();
        boolean fresh = this.attitudeFlag && this.hasAttitude && now - this.attitudeFreshMs <= 400L;
        float target = fresh ? 1.0F : 0.0F;
        float step = frameDtSeconds / (target > this.poseRamp ? 0.28F : 0.36F);
        if (this.poseRamp < target) {
            this.poseRamp = Math.min(target, this.poseRamp + step);
        } else if (this.poseRamp > target) {
            this.poseRamp = Math.max(target, this.poseRamp - step);
        }

        if (this.poseRamp <= 0.002F) {
            this.poseRamp = 0.0F;
            return null;
        }

        float yawRad = (float) Math.toRadians(180.0 - bodyYaw);
        Quaternionf hover = this.customPosePath
                ? new Quaternionf()
                : new Quaternionf().rotationY(yawRad).mul(HoverPose.lean(this.entity, bodyYaw));
        Quaternionf flight = new Quaternionf();
        if (this.hasAttitude) {
            double t;
            if (this.curAttitudeMs <= this.prevAttitudeMs) {
                t = 1.0;
            } else {
                t = (double) (now - this.curAttitudeMs) / (this.curAttitudeMs - this.prevAttitudeMs);
            }

            t = Math.max(0.0, Math.min(1.0, t));
            flight.set(this.prevAttitude).slerp(this.curAttitude, (float) t);
            flight.normalize();
        } else {
            flight.set(hover);
        }

        if (this.customPosePath) {
            flight.mul(new Quaternionf().rotationY((float) Math.toRadians(bodyYaw)));
        } else {
            flight.mul(new Quaternionf().rotationY(3.1415927F));
            flight.mul(new Quaternionf().rotationX((float) Math.toRadians(-90.0)));
        }

        flight.normalize();
        return hover.slerp(flight, this.poseRamp);
    }

    double[] renderPose(long nowMs) {
        double x = this.entity.getX();
        double y = this.entity.getY();
        double z = this.entity.getZ();
        float yaw = this.entity.getViewYRot(0.0F);
        if (this.hasMotion) {
            double t;
            if (this.curMs <= this.prevMs) {
                t = 1.0;
            } else {
                t = (double) (nowMs - this.curMs) / (this.curMs - this.prevMs);
            }

            t = Math.max(0.0, Math.min(1.0, t));
            x = this.prevX + (this.curX - this.prevX) * t;
            y = this.prevY + (this.curY - this.prevY) * t;
            z = this.prevZ + (this.curZ - this.prevZ) * t;
            float deltaYaw = (this.curYaw - this.prevYaw + 540.0F) % 360.0F - 180.0F;
            yaw = this.prevYaw + deltaYaw * (float) t;
        }

        return new double[] {x, y, z, yaw};
    }

    float updateBodyYaw(float viewYaw, float frameDtSeconds) {
        if (!this.bodyYawReady) {
            this.bodyYaw = viewYaw;
            this.bodyYawReady = true;
        }

        float target = this.bodyYaw;
        long now = System.currentTimeMillis();
        if (this.moveDirMs > 0L && now - this.moveDirMs <= 250L) {
            float facing = this.moveDirYaw;
            float viewToMove = Mth.wrapDegrees(viewYaw - facing);
            float abs = Math.abs(viewToMove);
            if (abs > 95.0F && abs < 265.0F) {
                facing -= 180.0F;
            }

            target = facing;
        }

        float ticks = Math.clamp(frameDtSeconds * 20.0F, 0.0F, 3.0F);
        float alpha = 1.0F - (float) Math.pow(0.699999988079071, ticks);
        this.bodyYaw = this.bodyYaw + Mth.wrapDegrees(target - this.bodyYaw) * alpha;
        float headBody = Mth.wrapDegrees(viewYaw - this.bodyYaw);
        if (headBody > 50.0F) {
            this.bodyYaw += headBody - 50.0F;
        } else if (headBody < -50.0F) {
            this.bodyYaw += headBody + 50.0F;
        }

        this.bodyYaw = Mth.wrapDegrees(this.bodyYaw);
        return this.bodyYaw;
    }

    Quaternionf renderAttitude(long nowMs) {
        if (!this.hasAttitude) {
            return null;
        }

        double t;
        if (this.curAttitudeMs <= this.prevAttitudeMs) {
            t = 1.0;
        } else {
            t = (double) (nowMs - this.curAttitudeMs) / (this.curAttitudeMs - this.prevAttitudeMs);
        }

        t = Math.max(0.0, Math.min(1.0, t));
        Quaternionf attitude = new Quaternionf(this.prevAttitude).slerp(this.curAttitude, (float) t);
        attitude.normalize();
        return attitude;
    }

    float sampleOdRamp(float dt) {
        boolean burning = (this.fxFlags & 4) != 0;
        if (burning) {
            this.odRamp = Math.min(1.0F, this.odRamp + dt / 0.7F);
        } else {
            this.odRamp = Math.max(0.0F, this.odRamp - dt / 0.9F);
        }

        if (this.odRamp <= 0.004F) {
            this.odRamp = 0.0F;
            this.odPath.clear();
            this.fxOdElapsed = -1.0F;
        }

        return this.odRamp;
    }

    void trackOdPath(double x, double y, double z) {
        Vec3 point = new Vec3(x, y, z);
        if (!this.odPath.isEmpty()) {
            Vec3 last = this.odPath.get(this.odPath.size() - 1);
            double step = last.distanceTo(point);
            if (step > 512.0) {
                this.odPath.clear();
            } else if (step < 1.0) {
                return;
            }
        }

        this.odPath.add(point);
        double keep = 1400.0;
        double acc = 0.0;
        int cut = -1;

        for (int i = this.odPath.size() - 1; i > 0; i--) {
            acc += this.odPath.get(i).distanceTo(this.odPath.get(i - 1));
            if (acc > keep) {
                cut = i;
                break;
            }
        }

        if (cut > 0) {
            this.odPath.subList(0, cut).clear();
        }

        if (this.odPath.size() > 800) {
            this.odPath.subList(0, this.odPath.size() - 800).clear();
        }
    }
}
