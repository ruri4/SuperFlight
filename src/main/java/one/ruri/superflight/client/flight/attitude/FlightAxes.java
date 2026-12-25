package one.ruri.superflight.client.flight.attitude;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Derives camera, model, and aircraft basis vectors from physics and render attitudes. */
public final class FlightAxes {
    private FlightAxes() {}

    public static Quaternionf getCameraRotation() {
        float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Quaternionf interpolated = new Quaternionf(FlightAttitude.PREV_ATTITUDE)
                .slerp(FlightAttitude.ATTITUDE, Math.max(0.0F, Math.min(1.0F, partial)));
        return interpolated.mul(new Quaternionf().rotationY(3.1415927F));
    }

    public static Quaternionf getModelRotation() {
        Quaternionf q = new Quaternionf(FlightAttitude.ATTITUDE);
        q.mul(new Quaternionf().rotationY(3.1415927F));
        return q;
    }

    public static Quaternionf getModelRotation(float partialTicks) {
        float t = Math.max(0.0F, Math.min(1.0F, partialTicks));
        Quaternionf q = new Quaternionf(FlightAttitude.PREV_ATTITUDE).slerp(FlightAttitude.ATTITUDE, t);
        q.mul(new Quaternionf().rotationY(3.1415927F));
        return q;
    }

    public static Quaternionf getRenderModelRotation() {
        Quaternionf q = new Quaternionf(RenderAttitude.RENDER_ATTITUDE);
        q.mul(new Quaternionf().rotationY(3.1415927F));
        return q;
    }

    public static Vec3 getAircraftForward() {
        Vector3f v = RenderAttitude.RENDER_ATTITUDE
                .transform(new Vector3f(0.0F, 0.0F, 1.0F))
                .normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getAircraftUp() {
        Vector3f v = RenderAttitude.RENDER_ATTITUDE
                .transform(new Vector3f(0.0F, 1.0F, 0.0F))
                .normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getAircraftRight() {
        Vector3f v = RenderAttitude.RENDER_ATTITUDE
                .transform(new Vector3f(1.0F, 0.0F, 0.0F))
                .normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getPhysicsForward() {
        Vector3f v = FlightAttitude.ATTITUDE
                .transform(new Vector3f(0.0F, 0.0F, 1.0F))
                .normalize();
        return new Vec3(v.x, v.y, v.z);
    }

    public static Vec3 getPhysicsUp() {
        Vector3f v = FlightAttitude.ATTITUDE
                .transform(new Vector3f(0.0F, 1.0F, 0.0F))
                .normalize();
        return new Vec3(v.x, v.y, v.z);
    }
}
