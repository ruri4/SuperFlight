package one.ruri.superflight.client.hud.frame;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.attitude.FlightAxes;
import one.ruri.superflight.client.hud.FlightSpeed;
import one.ruri.superflight.client.world.skip.TerrainProbe;

/** Flight telemetry calculations for heading, angle of attack, slip, vertical speed, and altitude. */
public final class FlightReadings {
    private FlightReadings() {}

    static double verticalSpeed() {
        return FlightSpeed.measuredVertical() * 20.0;
    }

    public static float playerHeading() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return 0.0F;
        }

        float heading = Mth.wrapDegrees(mc.player.getYRot() + 180.0F);
        return heading < 0.0F ? heading + 360.0F : heading;
    }

    static float angleOfAttack(LocalPlayer player) {
        Vec3 velocity = player.getDeltaMovement();
        double speed = velocity.length();
        if (speed < 0.05) {
            return 0.0F;
        }

        Vec3 direction = velocity.scale(1.0 / speed);
        double along = direction.dot(FlightAxes.getPhysicsForward());
        double across = direction.dot(FlightAxes.getPhysicsUp());
        return (float) Math.toDegrees(Math.atan2(-across, Math.max(0.05, along)));
    }

    public static float playerSlip() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) {
            return 0.0F;
        } else {
            Vec3 look = player.getLookAngle();
            Vec3 motion = player.getDeltaMovement();
            double lookLength = Math.sqrt(look.x * look.x + look.z * look.z);
            double motionLength = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            if (!(lookLength < 1.0E-4) && !(motionLength < 0.05)) {
                double forwardX = look.x / lookLength;
                double forwardZ = look.z / lookLength;
                double forward = (motion.x * forwardX + motion.z * forwardZ) / motionLength;
                double right = (motion.x * -forwardZ + motion.z * forwardX) / motionLength;
                return forward < 0.05 ? 0.0F : (float) (-Math.toDegrees(Math.atan2(right, forward)));
            } else {
                return 0.0F;
            }
        }
    }

    static double radarAltitude(LocalPlayer player) {
        return TerrainProbe.radarAltitude(player);
    }
}
