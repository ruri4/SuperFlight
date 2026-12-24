package one.ruri.superflight.client.flight;

public final class MachBinds {
    public static final int PANEL = 0;
    public static final int BOOST = 1;
    public static final int AUTOPILOT = 2;
    public static final int SPEED_LOCK = 3;
    public static final int CAM_DISTANCE = 4;
    public static final int PITCH_POS = 5;
    public static final int PITCH_NEG = 6;
    public static final int ROLL_POS = 7;
    public static final int ROLL_NEG = 8;
    public static final int YAW_POS = 9;
    public static final int YAW_NEG = 10;
    public static final int THROTTLE_POS = 11;
    public static final int THROTTLE_NEG = 12;
    public static final int DOWNSHIFT = 13;
    public static final int COUNT = 14;
    public static final int FIRST_AXIS_ACTION = 5;
    public static final int TYPE_SINGLE = 0;
    public static final int TYPE_COMBO = 1;
    public static final int TYPE_MULTI = 2;
    private static final int MOUSE_BASE = 1000;
    public static final int WHEEL_UP = 2000;
    public static final int WHEEL_DOWN = 2001;
    private static final int WHEEL_BASE_START = 2000;

    private MachBinds() {}

    public static void bindSingle(int action, int token) {
        BindStore.store(action, "S:" + BindStore.formatToken(token));
    }

    public static void bindCombo(int action, int[] tokens) {
        StringBuilder text = new StringBuilder("C:");

        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                text.append('+');
            }

            text.append(BindStore.formatToken(tokens[i]));
        }

        BindStore.store(action, text.toString());
    }

    public static void bindMulti(int action, int token, int presses, int intervalMs) {
        BindStore.store(action, "M:" + BindStore.formatToken(token) + "x" + presses + "@" + intervalMs);
    }

    public static void clear(int action) {
        BindStore.store(action, "");
    }

    public static boolean isBound(int action) {
        BindStore.ensureLoaded();
        return BindStore.KEYS[action].length > 0;
    }

    public static int type(int action) {
        BindStore.ensureLoaded();
        return BindStore.TYPE[action];
    }

    public static int presses(int action) {
        BindStore.ensureLoaded();
        return BindStore.PRESSES[action];
    }

    public static int interval(int action) {
        BindStore.ensureLoaded();
        return BindStore.INTERVAL[action];
    }

    public static int[] keys(int action) {
        BindStore.ensureLoaded();
        return (int[]) BindStore.KEYS[action].clone();
    }

    public static boolean isSingle(int action, int token) {
        BindStore.ensureLoaded();
        return BindStore.TYPE[action] == 0 && BindStore.KEYS[action].length == 1 && BindStore.KEYS[action][0] == token;
    }

    public static boolean isAxisAction(int action) {
        return action >= 5 && action < 13;
    }
}
