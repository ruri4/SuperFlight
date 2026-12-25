package one.ruri.superflight.client.render.remote;

import java.util.List;
import net.minecraft.client.Minecraft;
import org.joml.Quaternionf;

public final class RemoteFxCollector {
    static long lastRemoteFxLogMs;

    private RemoteFxCollector() {}

    public static void collectRemoteFx(List<RemotePilots.RemoteFxState> out, float frameDtSeconds) {
        out.clear();
        if (!RemotePilots.DRIVEN.isEmpty() && Minecraft.getInstance().level != null) {
            long nowMs = System.currentTimeMillis();

            for (RemotePilot driven : RemotePilots.DRIVEN.values()) {
                if (RemoteHeadSync.isFresh(driven.id)
                        && !driven.entity.isRemoved()
                        && nowMs - driven.fxFreshMs <= 1000L) {
                    RemotePilots.RemoteFxState state = new RemotePilots.RemoteFxState();
                    state.entityId = driven.id;
                    state.playerId = driven.playerId;
                    state.flags = driven.flags;
                    double[] pose = driven.renderPose(nowMs);
                    state.x = pose[0];
                    state.y = pose[1];
                    state.z = pose[2];
                    state.yaw = (float) pose[3];
                    Quaternionf attitude = driven.renderAttitude(nowMs);
                    if (attitude != null) {
                        state.attitude.set(attitude);
                        state.hasAttitude = true;
                    }

                    state.fxFlags = driven.fxFlags;
                    state.stage = driven.fxStage;
                    state.throttle = driven.fxThrottle;
                    float ease = 1.0F - (float) Math.exp(-Math.max(0.001F, frameDtSeconds) * 22.0F);
                    driven.renderPlume = driven.renderPlume + (driven.fxPlume - driven.renderPlume) * ease;
                    driven.renderReveal = driven.renderReveal + (driven.fxReveal - driven.renderReveal) * ease;
                    driven.renderThrottle = driven.renderThrottle + (driven.fxThrottle - driven.renderThrottle) * ease;
                    state.rawPlume = driven.fxPlume;
                    state.rawReveal = driven.fxReveal;
                    state.plume = driven.renderPlume;
                    state.reveal = driven.renderReveal;
                    state.throttle = driven.renderThrottle;
                    state.countdownProgress = driven.fxCountdownProgress;
                    state.odElapsed = driven.fxOdElapsed;
                    state.odScale = driven.fxOdScale;
                    state.odCamDist = driven.fxOdCamDist;
                    state.odRamp = driven.sampleOdRamp(frameDtSeconds);
                    state.velX = driven.fxVelX;
                    state.velY = driven.fxVelY;
                    state.velZ = driven.fxVelZ;
                    state.speed =
                            Math.sqrt(state.velX * state.velX + state.velY * state.velY + state.velZ * state.velZ);
                    state.odPath = driven.odPath;
                    out.add(state);
                }
            }
        }
    }

    static void logRemoteFx(String text) {
        long now = System.currentTimeMillis();
        if (now - lastRemoteFxLogMs >= 1000L) {
            lastRemoteFxLogMs = now;
            RemoteSyncLog.syncLog(text);
        }
    }
}
