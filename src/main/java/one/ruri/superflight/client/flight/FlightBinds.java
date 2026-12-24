package one.ruri.superflight.client.flight;

import one.ruri.superflight.FxConfig;

public final class FlightBinds {
    public static final int PITCH = 0;
    public static final int ROLL = 1;
    public static final int YAW = 2;
    public static final int THROTTLE = 3;
    public static final int AXIS_COUNT = 4;
    private static final float DIGITAL_IMPULSE = 7.0F;
    private static final float WHEEL_IMPULSE = 2.0F;
    private static final double YAW_MOUSE_GAIN = 0.2;
    private static final float YAW_WHEEL_IMPULSE = 0.5F;
    private static final double THROTTLE_MOUSE_SCALE = 0.02;
    private static final double THROTTLE_WHEEL_STEP = 0.1;
    private static final double[] mouseAccum = new double[4];

    private FlightBinds() {}

    public static void routeMouse(double yawDelta, double pitchDelta) {
        for (int axis = 0; axis < 4; axis++) {
            String spec = mouseSpec(axis);
            if (!spec.isEmpty()) {
                double sign = spec.charAt(0) == '-' ? -1.0 : 1.0;
                char mode = spec.charAt(spec.length() - 1);
                double delta = mode == 'X' ? yawDelta : pitchDelta;
                mouseAccum[axis] = mouseAccum[axis] + delta * 0.15 * sign;
            }
        }
    }

    public static float takeRoll() {
        float value =
                (float) mouseAccum[1] + digital(1) * 7.0F + (MachBinds.takeWheel(7) - MachBinds.takeWheel(8)) * 2.0F;
        mouseAccum[1] = 0.0;
        return value;
    }

    public static float takePitch() {
        float value =
                (float) mouseAccum[0] + digital(0) * 7.0F + (MachBinds.takeWheel(5) - MachBinds.takeWheel(6)) * 2.0F;
        mouseAccum[0] = 0.0;
        return value;
    }

    public static float takeYaw() {
        float value = digital(2)
                + (float) Math.max(-0.75, Math.min(0.75, mouseAccum[2] * 0.2))
                + (MachBinds.takeWheel(9) - MachBinds.takeWheel(10)) * 0.5F;
        mouseAccum[2] = 0.0;
        return Math.max(-1.0F, Math.min(1.0F, value));
    }

    public static double takeThrottleNudge() {
        double nudge = mouseAccum[3] * 0.02 + (MachBinds.takeWheel(11) - MachBinds.takeWheel(12)) * 0.1;
        mouseAccum[3] = 0.0;
        return nudge;
    }

    public static void discardThrottleNudge() {
        mouseAccum[3] = 0.0;
        MachBinds.discardWheel(11);
        MachBinds.discardWheel(12);
    }

    public static boolean throttleUp() {
        return MachBinds.held(11);
    }

    public static boolean throttleDown() {
        return MachBinds.held(12);
    }

    public static void resetMouse() {
        for (int axis = 0; axis < 4; axis++) {
            mouseAccum[axis] = 0.0;
        }
    }

    public static void reset() {
        resetMouse();
        MachBinds.clearAxisWheel();
    }

    private static float digital(int axis) {
        int pos;
        int neg;
        switch (axis) {
            case 0:
                pos = 5;
                neg = 6;
                break;
            case 1:
                pos = 7;
                neg = 8;
                break;
            case 2:
                pos = 9;
                neg = 10;
                break;
            default:
                pos = 11;
                neg = 12;
        }

        return (MachBinds.held(pos) ? 1.0F : 0.0F) - (MachBinds.held(neg) ? 1.0F : 0.0F);
    }

    private static String mouseSpec(int axis) {
        if (!FxConfig.SPEC.isLoaded()) {
            return axis == 0 ? "Y" : (axis == 1 ? "X" : "");
        }

        return switch (axis) {
            case 0 -> (String) FxConfig.BIND_PITCH_MOUSE.get();
            case 1 -> (String) FxConfig.BIND_ROLL_MOUSE.get();
            case 2 -> (String) FxConfig.BIND_YAW_MOUSE.get();
            default -> (String) FxConfig.BIND_THROTTLE_MOUSE.get();
        };
    }
}
