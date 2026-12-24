package one.ruri.superflight.client.flight;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.ui.ControlPanelKey;
import org.lwjgl.sdl.SDLMouse;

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
    private static final int[] TYPE = new int[COUNT];
    private static final int[][] KEYS = new int[COUNT][];
    private static final int[] PRESSES = new int[COUNT];
    private static final int[] INTERVAL = new int[COUNT];
    private static final boolean[] WAS_ALL_DOWN = new boolean[COUNT];
    private static final boolean[] WAS_KEY_DOWN = new boolean[COUNT];
    private static final int[] MULTI_HITS = new int[COUNT];
    private static final long[] MULTI_LAST_MS = new long[COUNT];
    private static final int[] WHEEL_HITS = new int[COUNT];
    private static boolean loaded;
    private static final int WHEEL_BASE_START = 2000;

    private MachBinds() {}

    public static void ensureLoaded() {
        if (!loaded) {
            reload();
        }
    }

    public static void reload() {
        loaded = true;

        for (int i = 0; i < COUNT; i++) {
            parse(i, spec(i));
        }
    }

    private static String spec(int action) {
        if (!FxConfig.SPEC.isLoaded()) {
            return switch (action) {
                case 0 -> "S:k21";
                case 1 -> "S:k25";
                case 13 -> "S:k27";
                default -> "";
            };
        }

        return switch (action) {
            case 0 -> (String) FxConfig.BIND_PANEL.get();
            case 1 -> (String) FxConfig.BIND_BOOST.get();
            case 2 -> (String) FxConfig.BIND_AUTOPILOT.get();
            default -> (String) FxConfig.BIND_SPEED_LOCK.get();
            case 4 -> (String) FxConfig.BIND_CAM_DISTANCE.get();
            case 5 -> (String) FxConfig.BIND_PITCH_POS.get();
            case 6 -> (String) FxConfig.BIND_PITCH_NEG.get();
            case 7 -> (String) FxConfig.BIND_ROLL_POS.get();
            case 8 -> (String) FxConfig.BIND_ROLL_NEG.get();
            case 9 -> (String) FxConfig.BIND_YAW_POS.get();
            case 10 -> (String) FxConfig.BIND_YAW_NEG.get();
            case 11 -> (String) FxConfig.BIND_THROTTLE_POS.get();
            case 12 -> (String) FxConfig.BIND_THROTTLE_NEG.get();
            case 13 -> (String) FxConfig.BIND_DOWNSHIFT.get();
        };
    }

    private static void store(int action, String value) {
        if (FxConfig.SPEC.isLoaded()) {
            switch (action) {
                case 0:
                    FxConfig.setValue(FxConfig.BIND_PANEL, value);
                    break;
                case 1:
                    FxConfig.setValue(FxConfig.BIND_BOOST, value);
                    break;
                case 2:
                    FxConfig.setValue(FxConfig.BIND_AUTOPILOT, value);
                    break;
                case 3:
                default:
                    FxConfig.setValue(FxConfig.BIND_SPEED_LOCK, value);
                    break;
                case 4:
                    FxConfig.setValue(FxConfig.BIND_CAM_DISTANCE, value);
                    break;
                case 5:
                    FxConfig.setValue(FxConfig.BIND_PITCH_POS, value);
                    break;
                case 6:
                    FxConfig.setValue(FxConfig.BIND_PITCH_NEG, value);
                    break;
                case 7:
                    FxConfig.setValue(FxConfig.BIND_ROLL_POS, value);
                    break;
                case 8:
                    FxConfig.setValue(FxConfig.BIND_ROLL_NEG, value);
                    break;
                case 9:
                    FxConfig.setValue(FxConfig.BIND_YAW_POS, value);
                    break;
                case 10:
                    FxConfig.setValue(FxConfig.BIND_YAW_NEG, value);
                    break;
                case 11:
                    FxConfig.setValue(FxConfig.BIND_THROTTLE_POS, value);
                    break;
                case 12:
                    FxConfig.setValue(FxConfig.BIND_THROTTLE_NEG, value);
                    break;
                case 13:
                    FxConfig.setValue(FxConfig.BIND_DOWNSHIFT, value);
            }

            FxConfig.saveClient();
            reload();
            if (action == 0) {
                ControlPanelKey.applyMachBind();
            }
        }
    }

    private static void parse(int action, String value) {
        TYPE[action] = 0;
        KEYS[action] = new int[0];
        PRESSES[action] = 3;
        INTERVAL[action] = 250;
        WAS_ALL_DOWN[action] = false;
        WAS_KEY_DOWN[action] = false;
        MULTI_HITS[action] = 0;
        MULTI_LAST_MS[action] = 0L;
        if (value != null && !value.isEmpty() && value.length() >= 2) {
            try {
                char kind = value.charAt(0);
                String body = value.substring(2);
                switch (kind) {
                    case 'C':
                        String[] parts = body.split("\\+");
                        int[] keys = new int[parts.length];

                        for (int i = 0; i < parts.length; i++) {
                            keys[i] = parseToken(parts[i]);
                        }

                        TYPE[action] = 1;
                        KEYS[action] = keys;
                        break;
                    case 'M':
                        int x = body.indexOf(120);
                        int at = body.indexOf(64);
                        if (x >= 0 && at >= 0 && at >= x) {
                            TYPE[action] = 2;
                            KEYS[action] = new int[] {parseToken(body.substring(0, x))};
                            PRESSES[action] = Math.max(2, Math.min(5, Integer.parseInt(body.substring(x + 1, at))));
                            INTERVAL[action] = Math.max(80, Math.min(1000, Integer.parseInt(body.substring(at + 1))));
                            break;
                        }

                        return;
                    default:
                        TYPE[action] = 0;
                        KEYS[action] = new int[] {parseToken(body)};
                }
            } catch (RuntimeException ignored) {
                // Malformed bind strings fall back to unbound.
                TYPE[action] = 0;
                KEYS[action] = new int[0];
            }
        }
    }

    private static int parseToken(String token) {
        if (token.equals("wu")) {
            return 2000;
        }

        if (token.equals("wd")) {
            return 2001;
        }

        char type = token.charAt(0);
        int code = Integer.parseInt(token.substring(1));
        return type == 109 ? 1000 + code : code;
    }

    public static void bindSingle(int action, int token) {
        store(action, "S:" + formatToken(token));
    }

    public static void bindCombo(int action, int[] tokens) {
        StringBuilder text = new StringBuilder("C:");

        for (int i = 0; i < tokens.length; i++) {
            if (i > 0) {
                text.append('+');
            }

            text.append(formatToken(tokens[i]));
        }

        store(action, text.toString());
    }

    public static void bindMulti(int action, int token, int presses, int intervalMs) {
        store(action, "M:" + formatToken(token) + "x" + presses + "@" + intervalMs);
    }

    public static void clear(int action) {
        store(action, "");
    }

    public static boolean isBound(int action) {
        ensureLoaded();
        return KEYS[action].length > 0;
    }

    public static int type(int action) {
        ensureLoaded();
        return TYPE[action];
    }

    public static int presses(int action) {
        ensureLoaded();
        return PRESSES[action];
    }

    public static int interval(int action) {
        ensureLoaded();
        return INTERVAL[action];
    }

    public static int[] keys(int action) {
        ensureLoaded();
        return (int[]) KEYS[action].clone();
    }

    public static int keyToken(int keyCode) {
        return keyCode;
    }

    public static int mouseToken(int button) {
        return 1000 + button;
    }

    private static String formatToken(int token) {
        if (token == 2000) {
            return "wu";
        } else if (token == 2001) {
            return "wd";
        } else {
            return token >= 1000 ? "m" + (token - 1000) : "k" + token;
        }
    }

    public static Key inputKey(int token) {
        if (token >= 2000) {
            return InputConstants.UNKNOWN;
        } else {
            return token >= 1000 ? Type.MOUSE.getOrCreate(token - 1000) : Type.KEYBOARD.getOrCreate(token);
        }
    }

    public static int tokenOf(Key key) {
        if (key == null) {
            return 0;
        } else {
            return key.getType() == Type.MOUSE ? mouseToken(key.getValue()) : keyToken(key.getValue());
        }
    }

    public static boolean isSingle(int action, int token) {
        ensureLoaded();
        return TYPE[action] == 0 && KEYS[action].length == 1 && KEYS[action][0] == token;
    }

    public static String label(int token) {
        if (token == 2000) {
            return "WHEEL UP";
        }

        if (token == 2001) {
            return "WHEEL DOWN";
        }

        if (token >= 1000 && token < 2000) {
            int button = token - 1000;

            return switch (button) {
                case InputConstants.MOUSE_BUTTON_LEFT -> "MOUSE LEFT";
                case InputConstants.MOUSE_BUTTON_RIGHT -> "MOUSE RIGHT";
                case InputConstants.MOUSE_BUTTON_MIDDLE -> "MOUSE MIDDLE";
                default -> "MOUSE " + button;
            };
        } else {
            try {
                return Type.KEYBOARD.getOrCreate(token).getDisplayName().getString();
            } catch (RuntimeException ignored) {
                // Unrecognized key tokens show a placeholder label.
                return "?";
            }
        }
    }

    public static String describe(int action) {
        ensureLoaded();
        int[] keys = KEYS[action];
        if (keys.length == 0) {
            return "UNBOUND";
        }

        return switch (TYPE[action]) {
            case 1 -> {
                StringBuilder text = new StringBuilder();

                for (int i = 0; i < keys.length; i++) {
                    if (i > 0) {
                        text.append(" + ");
                    }

                    text.append(label(keys[i]));
                }

                yield text.toString();
            }
            case 2 -> label(keys[0]) + " ×" + PRESSES[action] + " / " + INTERVAL[action] + "ms";
            default -> label(keys[0]);
        };
    }

    public static String name(int action) {
        return switch (action) {
            case 0 -> "PANEL";
            case 1 -> "BOOST";
            case 2 -> "AUTOPILOT";
            case 3 -> "SPEED LOCK";
            case 4 -> "CAMERA DISTANCE";
            case 5 -> "PITCH + (NOSE DOWN)";
            case 6 -> "PITCH - (NOSE UP)";
            case 7 -> "ROLL + (RIGHT)";
            case 8 -> "ROLL - (LEFT)";
            case 9 -> "YAW + (LEFT)";
            case 10 -> "YAW - (RIGHT)";
            case 11 -> "THROTTLE +";
            case 12 -> "THROTTLE - / BRAKE";
            case 13 -> "DOWNSHIFT";
            default -> "BINDING";
        };
    }

    public static boolean isAxisAction(int action) {
        return action >= 5 && action < 13;
    }

    public static boolean wheelBound() {
        ensureLoaded();

        for (int action = 0; action < COUNT; action++) {
            if (TYPE[action] == 0 && KEYS[action].length == 1 && (KEYS[action][0] == 2000 || KEYS[action][0] == 2001)) {
                return true;
            }
        }

        return false;
    }

    public static boolean onWheel(double delta) {
        ensureLoaded();
        if (delta == 0.0) {
            return false;
        }

        int token = delta > 0.0 ? 2000 : 2001;
        int notches = Math.max(1, (int) Math.round(Math.abs(delta)));
        boolean matched = false;

        for (int action = 0; action < COUNT; action++) {
            if (TYPE[action] == 0 && KEYS[action].length == 1 && KEYS[action][0] == token) {
                WHEEL_HITS[action] = WHEEL_HITS[action] + notches;
                matched = true;
            }
        }

        return matched;
    }

    public static int takeWheel(int action) {
        ensureLoaded();
        int hits = WHEEL_HITS[action];
        WHEEL_HITS[action] = 0;
        return hits;
    }

    public static void discardWheel(int action) {
        if (action >= 0 && action < COUNT) {
            WHEEL_HITS[action] = 0;
        }
    }

    public static void clearAxisWheel() {
        for (int action = 5; action < 13; action++) {
            WHEEL_HITS[action] = 0;
        }
    }

    public static boolean held(int action) {
        ensureLoaded();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.gui.screen() == null && mc.getWindow() != null) {
            int[] keys = KEYS[action];
            if (keys.length != 0 && TYPE[action] != 2) {
                for (int key : keys) {
                    if (!down(key)) {
                        return false;
                    }
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean pressed(int action) {
        ensureLoaded();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.gui.screen() == null && mc.getWindow() != null) {
            int[] keys = KEYS[action];
            if (keys.length == 0) {
                return false;
            }

            if (TYPE[action] != 0 || keys.length != 1 || keys[0] != 2000 && keys[0] != 2001) {
                if (TYPE[action] == 2) {
                    boolean down = down(keys[0]);
                    boolean was = WAS_KEY_DOWN[action];
                    WAS_KEY_DOWN[action] = down;
                    if (down && !was) {
                        long now = System.currentTimeMillis();
                        boolean insideWindow =
                                MULTI_HITS[action] > 0 && now - MULTI_LAST_MS[action] <= INTERVAL[action];
                        MULTI_HITS[action] = insideWindow ? MULTI_HITS[action] + 1 : 1;
                        MULTI_LAST_MS[action] = now;
                        if (MULTI_HITS[action] >= PRESSES[action]) {
                            MULTI_HITS[action] = 0;
                            return true;
                        } else {
                            return false;
                        }
                    } else {
                        return false;
                    }
                } else {
                    boolean all = true;

                    for (int key : keys) {
                        if (!down(key)) {
                            all = false;
                            break;
                        }
                    }

                    boolean was = WAS_ALL_DOWN[action];
                    WAS_ALL_DOWN[action] = all;
                    return all && !was;
                }
            } else if (WHEEL_HITS[action] > 0) {
                WHEEL_HITS[action]--;
                return true;
            } else {
                return false;
            }
        } else {
            WAS_ALL_DOWN[action] = false;
            WAS_KEY_DOWN[action] = false;
            return false;
        }
    }

    private static boolean down(int token) {
        if (token >= 2000 || token <= 0) {
            return false;
        }

        if (token >= 1000) {
            int button = token - 1000;
            return button >= 1
                    && button <= 31
                    && (SDLMouse.SDL_GetMouseState((FloatBuffer) null, (FloatBuffer) null) & (1 << (button - 1))) != 0;
        }

        return InputConstants.isKeyDown(token);
    }

    public static void reset() {
        for (int i = 0; i < COUNT; i++) {
            WAS_ALL_DOWN[i] = false;
            WAS_KEY_DOWN[i] = false;
            MULTI_HITS[i] = 0;
            MULTI_LAST_MS[i] = 0L;
            WHEEL_HITS[i] = 0;
        }
    }
}
