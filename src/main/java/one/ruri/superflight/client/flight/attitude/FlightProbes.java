package one.ruri.superflight.client.flight.attitude;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import one.ruri.superflight.client.flight.elytra.ElytraPhysics;
import org.joml.Vector3f;

/** Exposes diagnostic flight probe values and angular rate state. */
public final class FlightProbes {
    static final Vector3f OMEGA = new Vector3f();
    static int lastTravelTick = -2147483648;
    static int travelCalls;
    static int probeActive;
    static int probeFlying;
    static double probeThrust;
    static double probeVIn;
    static double probeVOut;
    static float probeYawInput;

    private FlightProbes() {}

    public static double probeThrustAccel() {
        return probeThrust;
    }

    public static double probeVelocityIn() {
        return probeVIn;
    }

    public static double probeVelocityOut() {
        return probeVOut;
    }

    public static int probeTravelRan() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.tickCount == lastTravelTick ? 1 : 0;
    }

    public static float probeYawInput() {
        return probeYawInput;
    }

    public static float probeYaw() {
        return FlightAttitude.camYawDeg;
    }

    public static float probePitch() {
        return FlightAttitude.camPitchDeg;
    }

    public static float probeRoll() {
        return FlightAttitude.camRollDeg;
    }

    public static float probeOmega(int axis) {
        return axis == 0 ? OMEGA.x : (axis == 1 ? OMEGA.y : OMEGA.z);
    }

    public static int probeTravelCalls() {
        return travelCalls;
    }

    public static int probeActiveFlag() {
        return probeActive;
    }

    public static int probeFlyingFlag() {
        return probeFlying;
    }

    public static int probeWearingFlag(LocalPlayer player) {
        return player != null && ElytraPhysics.wearingUnit(player) ? 1 : 0;
    }
}
