package one.ruri.superflight.client.render.effect;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.flight.attitude.FlightAxes;
import one.ruri.superflight.client.flight.attitude.RealisticFlight;
import one.ruri.superflight.config.client.TrailSettings;
import org.joml.Vector3f;

public final class EffectAnchor {
    public static Vec3 offset() {
        return new Vec3(
                TrailSettings.EFFECT_OFFSET_X.get(),
                TrailSettings.EFFECT_OFFSET_Y.get(),
                TrailSettings.EFFECT_OFFSET_Z.get());
    }

    public static boolean bodyFrame(LocalPlayer player) {
        return player != null && RealisticFlight.isRealisticFlying(player);
    }

    public static Vec3 up(LocalPlayer player) {
        return bodyFrame(player) ? FlightAxes.getAircraftUp() : new Vec3(0.0, 1.0, 0.0);
    }

    public static Vec3 right(LocalPlayer player) {
        return bodyFrame(player) ? FlightAxes.getAircraftRight() : new Vec3(1.0, 0.0, 0.0);
    }

    public static Vec3 axis(LocalPlayer player, Vec3 velocity) {
        if (bodyFrame(player)) {
            return FlightAxes.getAircraftForward();
        } else {
            return velocity.lengthSqr() > 1.0E-6 ? velocity.normalize() : Vec3.ZERO;
        }
    }

    public static Vec3 origin(LocalPlayer player, float partialTicks, double height) {
        return player.getPosition(partialTicks).add(up(player).scale(height));
    }

    public static Vec3 local(LocalPlayer player, double x, double y, double z) {
        return !bodyFrame(player)
                ? new Vec3(x, y, z)
                : right(player)
                        .scale(x)
                        .add(up(player).scale(y))
                        .add(axis(player, Vec3.ZERO).scale(z));
    }

    public static Vec3 local(LocalPlayer player, Vec3 offset) {
        return local(player, offset.x, offset.y, offset.z);
    }

    public static Vec3 modelLocal(LocalPlayer player, double x, double y, double z) {
        if (player != null && RealisticFlight.isRealisticFlying(player)) {
            Vector3f local = new Vector3f((float) x, (float) y, (float) z);
            local.rotate(EffectSpace.rotation());
            return new Vec3(local.x, local.y, local.z);
        } else {
            return new Vec3(x, y, z);
        }
    }

    public static Vec3 modelOrigin(LocalPlayer player, float partialTicks, double x, double y, double z) {
        Vec3 base = player == null ? Vec3.ZERO : player.getPosition(partialTicks);
        return base.add(modelLocal(player, x, y, z));
    }

    public static Vec3 chargeAnchor(LocalPlayer player, float partialTicks) {
        return modelOrigin(player, partialTicks, 0.0, 1.0, 0.0).add(EffectOffsets.worldOffset(player, "orb"));
    }

    private EffectAnchor() {}
}
