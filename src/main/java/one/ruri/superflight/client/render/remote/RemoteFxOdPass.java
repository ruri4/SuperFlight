package one.ruri.superflight.client.render.remote;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.audio.RemoteAudioCue;
import one.ruri.superflight.client.render.TerrainSight;
import one.ruri.superflight.client.render.meteor.OdMeteorFx;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class RemoteFxOdPass {
    private static final Map<Integer, OdSmooth> OD_SMOOTH = new HashMap<>();
    private static final Map<Integer, Boolean> OD_EXIT_SOUNDED = new HashMap<>();

    private RemoteFxOdPass() {}

    static void render(
            Minecraft mc,
            Vec3 camPos,
            float frameDt,
            GpuTextureView depthCopy,
            int depthWidth,
            int depthHeight,
            List<RemotePilots.RemoteFxState> states) {
        Set<Integer> activeOd = new HashSet<>();

        for (RemotePilots.RemoteFxState state : states) {
            if (!(state.odRamp <= 0.004F)) {
                OdSmooth smooth = OD_SMOOTH.get(state.entityId);
                if (!(state.odElapsed < 0.0F) || smooth != null) {
                    Vector3f forward;
                    Vector3f up;
                    if (state.hasAttitude) {
                        Quaternionf attitude = new Quaternionf(state.attitude);
                        forward = attitude.transform(new Vector3f(0.0F, 0.0F, 1.0F))
                                .normalize();
                        up = attitude.transform(new Vector3f(0.0F, 1.0F, 0.0F)).normalize();
                    } else {
                        float yawRad = (float) Math.toRadians(state.yaw);
                        forward = new Vector3f((float) (-Math.sin(yawRad)), 0.0F, (float) Math.cos(yawRad));
                        up = new Vector3f(0.0F, 1.0F, 0.0F);
                    }

                    Vec3 axis = new Vec3(forward.x, forward.y, forward.z);
                    if (state.odPath != null && state.odPath.size() >= 2) {
                        Vec3 a = state.odPath.get(state.odPath.size() - 2);
                        Vec3 b = state.odPath.get(state.odPath.size() - 1);
                        Vec3 delta = b.subtract(a);
                        if (delta.lengthSqr() > 1.0E-6) {
                            axis = delta.normalize();
                        }
                    }

                    Vec3 head = new Vec3(
                            state.x + axis.x * 1.2 + up.x * 0.35,
                            state.y + axis.y * 1.2 + up.y * 0.35,
                            state.z + axis.z * 1.2 + up.z * 0.35);
                    double odDistance = Math.sqrt((state.x - camPos.x) * (state.x - camPos.x)
                            + (state.y - camPos.y) * (state.y - camPos.y)
                            + (state.z - camPos.z) * (state.z - camPos.z));
                    if (!(odDistance > 500000.0)) {
                        float scale = state.odScale > 1.0E-4F ? state.odScale : OdMeteorFx.currentScale();
                        double odReference = Math.max(2.0, state.odCamDist);
                        float odGain = (float) Math.max(1.0, Math.min(10.0, odDistance / odReference));
                        if (smooth == null) {
                            smooth = new OdSmooth();
                            OD_SMOOTH.put(state.entityId, smooth);
                        }

                        if (!smooth.init) {
                            smooth.head = head;
                            smooth.axis.set(axis.x, axis.y, axis.z);
                            smooth.localElapsed = Math.max(0.0F, state.odElapsed);
                            smooth.init = true;
                        } else {
                            float alpha = 1.0F - (float) Math.exp(-Math.max(0.001F, frameDt) * 18.0F);
                            smooth.head = new Vec3(
                                    smooth.head.x + (head.x - smooth.head.x) * alpha,
                                    smooth.head.y + (head.y - smooth.head.y) * alpha,
                                    smooth.head.z + (head.z - smooth.head.z) * alpha);
                            smooth.axis.lerp(new Vector3f((float) axis.x, (float) axis.y, (float) axis.z), alpha);
                            if (smooth.axis.lengthSquared() < 1.0E-6F) {
                                smooth.axis.set((float) axis.x, (float) axis.y, (float) axis.z);
                            } else {
                                smooth.axis.normalize();
                            }

                            smooth.localElapsed = smooth.localElapsed + Math.max(0.0F, frameDt);
                            if (state.odElapsed >= 0.0F) {
                                float diff = state.odElapsed - smooth.localElapsed;
                                if (Math.abs(diff) > 0.3F) {
                                    smooth.localElapsed = state.odElapsed;
                                } else {
                                    smooth.localElapsed = smooth.localElapsed + diff * Math.min(1.0F, frameDt * 8.0F);
                                }
                            }
                        }

                        float elapsed = Math.max(0.0F, smooth.localElapsed);
                        float meteorTime = Math.max(0.0F, elapsed - 3.0F);
                        Vec3 smoothAxis = new Vec3(smooth.axis.x, smooth.axis.y, smooth.axis.z);
                        activeOd.add(state.entityId);
                        if (elapsed >= OdMeteorFx.flashSeconds()) {
                            if (OD_EXIT_SOUNDED.put(state.entityId, Boolean.TRUE) == null) {
                                RemoteAudioCue.playOdExit(smooth.head.x, smooth.head.y, smooth.head.z);
                                RemoteFxCollector.logRemoteFx("remote_od_exit d=" + fmt(odDistance) + " gain="
                                        + fmt(odGain) + " elapsed=" + fmt(elapsed));
                            }
                        } else {
                            OD_EXIT_SOUNDED.remove(state.entityId);
                        }

                        if (OdMeteorFx.shown() && !TerrainSight.lineOfSightBlocked(mc, camPos, smooth.head)) {
                            RemoteFxCollector.logRemoteFx(
                                    "remote_od_meteor d=" + fmt(odDistance) + " gain=" + fmt(odGain)
                                            + " ramp=" + fmt(state.odRamp) + " elapsed=" + fmt(elapsed)
                                            + " trail="
                                            + (state.odPath == null ? 0 : state.odPath.size()) + " occ="
                                            + (depthCopy != null ? "on" : "off") + " size=" + depthWidth
                                            + "x" + depthHeight);
                            RemoteMeteorFx.setRemoteSceneDepthView(depthCopy);
                            float flashAge = elapsed - OdMeteorFx.flashSeconds();
                            float flashGrowth = 1.0F;
                            if (flashAge >= 0.0F && flashAge < 1.2F) {
                                flashGrowth = (float) Math.max(1.0, Math.min(60.0, odDistance / 2000.0));
                            }

                            float renderGain = odGain * flashGrowth;
                            float rayScale =
                                    (float) Math.max(1.0, Math.min(40000.0, odDistance / 6000.0 * flashGrowth));
                            RemoteMeteorFx.renderRemote(
                                    mc,
                                    smooth.head,
                                    smoothAxis,
                                    meteorTime,
                                    state.odRamp,
                                    elapsed,
                                    scale,
                                    renderGain,
                                    0.0F,
                                    state.hasAttitude ? new Quaternionf(state.attitude) : null,
                                    rayScale);
                        }
                    }
                }
            }
        }

        if (!OD_SMOOTH.isEmpty()) {
            OD_SMOOTH.keySet().removeIf(id -> !activeOd.contains(id));
        }

        if (!OD_EXIT_SOUNDED.isEmpty()) {
            OD_EXIT_SOUNDED.keySet().removeIf(id -> !activeOd.contains(id));
        }
    }

    static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static final class OdSmooth {
        Vec3 head;
        final Vector3f axis = new Vector3f(0.0F, 0.0F, 1.0F);
        float localElapsed;
        boolean init;
    }
}
