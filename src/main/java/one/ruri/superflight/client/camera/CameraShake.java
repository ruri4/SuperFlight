package one.ruri.superflight.client.camera;

import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.render.FlightShake;
import one.ruri.superflight.client.render.effect.EffectClock;

/** Computes camera look angles and applies flight shake buzz. */
final class CameraShake {
    private static double buzzPhaseA;
    private static double buzzPhaseB;
    private static double buzzPhaseC;
    private static long buzzLastNanos;

    private CameraShake() {}

    static double[] lookAngles(Vec3 pos, Vec3 look) {
        double dx = look.x - pos.x;
        double dy = look.y - pos.y;
        double dz = look.z - pos.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horizontal)));
        return buzz(new double[] {pos.x, pos.y, pos.z, yaw, pitch});
    }

    static double[] buzz(double[] angles) {
        float amplitude = FlightShake.getShakeAmplitude();
        if (amplitude <= 0.01F) {
            return angles;
        }

        long now = EffectClock.nanos();
        double dt = buzzLastNanos == 0L ? 0.016 : Math.min(0.1, (now - buzzLastNanos) / 1.0E9);
        buzzLastNanos = now;
        double tau = 6.283185307179586 * dt;
        buzzPhaseA += tau * 23.0;
        buzzPhaseB += tau * 37.0;
        buzzPhaseC += tau * 51.0;
        angles[3] +=
                (Math.sin(buzzPhaseA) * 0.55 + Math.sin(buzzPhaseB) * 0.3 + Math.sin(buzzPhaseC) * 0.15) * amplitude;
        angles[4] += (Math.cos(buzzPhaseB) * 0.55 + Math.cos(buzzPhaseC) * 0.3 + Math.cos(buzzPhaseA * 1.3) * 0.15)
                * amplitude;
        return angles;
    }
}
