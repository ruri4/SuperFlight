package one.ruri.superflight.client.render.overlay;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.camera.CameraController;
import one.ruri.superflight.client.render.FlightFov;
import one.ruri.superflight.client.render.effect.EffectAnchor;
import one.ruri.superflight.client.render.effect.EffectOffsets;
import one.ruri.superflight.client.render.meteor.RawMeteorRenderer;
import one.ruri.superflight.config.client.CountdownSettings;
import one.ruri.superflight.config.client.GeneralSettings;
import org.joml.Vector3f;
import org.slf4j.Logger;

final class CountdownProjection {
    private static final Logger LOG = ModLog.forClass(CountdownProjection.class);
    private static boolean probed;

    private CountdownProjection() {}

    static float[] project(Minecraft mc, Vec3 world, int width, int height) {
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 camPos = camera.position();
        Vec3 rel = world.subtract(camPos);
        Vector3f basisForward = new Vector3f();
        Vector3f basisUp = new Vector3f();
        Vector3f basisRight = new Vector3f();
        RawMeteorRenderer.stageCameraBasis(basisForward, basisUp, basisRight);
        Vec3 forward = new Vec3(basisForward.x, basisForward.y, basisForward.z);
        Vec3 up = new Vec3(basisUp.x, basisUp.y, basisUp.z);
        Vec3 right = new Vec3(basisRight.x, basisRight.y, basisRight.z);
        double depth = rel.dot(forward);
        if (depth <= 0.1) {
            probeOnce(mc, camera, world, "behind", 0.0, 0.0);
            return new float[] {0.0F, 0.0F, 0.0F};
        } else {
            double tanHalf = tanHalfFov(mc);
            double aspect = (double) Math.max(width, 1) / Math.max(height, 1);
            double x = rel.dot(right) / (depth * tanHalf * aspect);
            double y = rel.dot(up) / (depth * tanHalf);
            float u = (float) (x * 0.5 + 0.5);
            float v = (float) (y * 0.5 + 0.5);
            probeOnce(mc, camera, world, "ok", u, v);
            return new float[] {u, v, 1.0F};
        }
    }

    private static void probeOnce(Minecraft mc, Camera camera, Vec3 world, String state, double u, double v) {
        if (!probed) {
            probed = true;
            LOG.debug(
                    "focus probe: state={} cam=({},{},{}) target=({},{},{}) uv=({},{}) tanHalf={} fovMult={}",
                    new Object[] {
                        state,
                        fmt(camera.position().x),
                        fmt(camera.position().y),
                        fmt(camera.position().z),
                        fmt(world.x),
                        fmt(world.y),
                        fmt(world.z),
                        fmt(u),
                        fmt(v),
                        fmt(tanHalfFov(mc)),
                        fmt(FlightFov.getFovMultiplier())
                    });
        }
    }

    private static String fmt(double value) {
        return String.format("%.3f", value);
    }

    private static float tanHalfFov(Minecraft mc) {
        float stage = RawMeteorRenderer.stageTanHalfFov();
        if (stage > 1.0E-4F) {
            return stage;
        }

        double base = mc.options.fov().get().intValue();
        float multiplier = FlightFov.getFovMultiplier();
        if ((GeneralSettings.FOV_IN_FIRST_PERSON.get()
                        || !mc.options.getCameraType().isFirstPerson())
                && !CameraController.isFlybyActive()) {
            multiplier = Math.max(1.0F, multiplier);
        }

        double effective = base * Math.max(0.2, multiplier);
        effective = Math.min(effective, 178.0);
        return (float) Math.tan(Math.toRadians(effective * 0.5));
    }

    static Vec3 starAnchor(LocalPlayer player, Vec3 renderPos) {
        double dx = CountdownSettings.FOCUS_STAR_X.get();
        double dy = CountdownSettings.FOCUS_STAR_Y.get() - 0.9;
        double dz = CountdownSettings.FOCUS_STAR_Z.get();
        Vec3 anchor = renderPos
                .add(EffectAnchor.modelLocal(player, 0.0, 1.0, 0.0))
                .add(EffectOffsets.worldOffset(player, "orb"));
        return anchor.add(EffectAnchor.modelLocal(player, dx, dy, dz));
    }
}
