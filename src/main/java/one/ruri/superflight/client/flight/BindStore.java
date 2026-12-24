package one.ruri.superflight.client.flight;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.ui.ControlPanelKey;
import one.ruri.superflight.config.client.HotkeySettings;

/** Loads, parses, persists, and encodes configured flight keybind definitions. */
public final class BindStore {
    static final int[] TYPE = new int[MachBinds.COUNT];
    static final int[][] KEYS = new int[MachBinds.COUNT][];
    static final int[] PRESSES = new int[MachBinds.COUNT];
    static final int[] INTERVAL = new int[MachBinds.COUNT];
    private static boolean loaded;

    private BindStore() {}

    public static void ensureLoaded() {
        if (!loaded) {
            reload();
        }
    }

    public static void reload() {
        loaded = true;

        for (int i = 0; i < MachBinds.COUNT; i++) {
            parse(i, spec(i));
        }
    }

    private static String spec(int action) {
        return switch (action) {
            case 0 -> (String) HotkeySettings.BIND_PANEL.get();
            case 1 -> (String) HotkeySettings.BIND_BOOST.get();
            case 2 -> (String) HotkeySettings.BIND_AUTOPILOT.get();
            default -> (String) HotkeySettings.BIND_SPEED_LOCK.get();
            case 4 -> (String) HotkeySettings.BIND_CAM_DISTANCE.get();
            case 5 -> (String) HotkeySettings.BIND_PITCH_POS.get();
            case 6 -> (String) HotkeySettings.BIND_PITCH_NEG.get();
            case 7 -> (String) HotkeySettings.BIND_ROLL_POS.get();
            case 8 -> (String) HotkeySettings.BIND_ROLL_NEG.get();
            case 9 -> (String) HotkeySettings.BIND_YAW_POS.get();
            case 10 -> (String) HotkeySettings.BIND_YAW_NEG.get();
            case 11 -> (String) HotkeySettings.BIND_THROTTLE_POS.get();
            case 12 -> (String) HotkeySettings.BIND_THROTTLE_NEG.get();
            case 13 -> (String) HotkeySettings.BIND_DOWNSHIFT.get();
        };
    }

    static void store(int action, String value) {
        switch (action) {
            case 0:
                FxConfig.setValue(HotkeySettings.BIND_PANEL, value);
                break;
            case 1:
                FxConfig.setValue(HotkeySettings.BIND_BOOST, value);
                break;
            case 2:
                FxConfig.setValue(HotkeySettings.BIND_AUTOPILOT, value);
                break;
            case 3:
            default:
                FxConfig.setValue(HotkeySettings.BIND_SPEED_LOCK, value);
                break;
            case 4:
                FxConfig.setValue(HotkeySettings.BIND_CAM_DISTANCE, value);
                break;
            case 5:
                FxConfig.setValue(HotkeySettings.BIND_PITCH_POS, value);
                break;
            case 6:
                FxConfig.setValue(HotkeySettings.BIND_PITCH_NEG, value);
                break;
            case 7:
                FxConfig.setValue(HotkeySettings.BIND_ROLL_POS, value);
                break;
            case 8:
                FxConfig.setValue(HotkeySettings.BIND_ROLL_NEG, value);
                break;
            case 9:
                FxConfig.setValue(HotkeySettings.BIND_YAW_POS, value);
                break;
            case 10:
                FxConfig.setValue(HotkeySettings.BIND_YAW_NEG, value);
                break;
            case 11:
                FxConfig.setValue(HotkeySettings.BIND_THROTTLE_POS, value);
                break;
            case 12:
                FxConfig.setValue(HotkeySettings.BIND_THROTTLE_NEG, value);
                break;
            case 13:
                FxConfig.setValue(HotkeySettings.BIND_DOWNSHIFT, value);
        }

        FxConfig.saveClient();
        reload();
        if (action == 0) {
            ControlPanelKey.applyMachBind();
        }
    }

    private static void parse(int action, String value) {
        TYPE[action] = 0;
        KEYS[action] = new int[0];
        PRESSES[action] = 3;
        INTERVAL[action] = 250;
        BindInput.WAS_ALL_DOWN[action] = false;
        BindInput.WAS_KEY_DOWN[action] = false;
        BindInput.MULTI_HITS[action] = 0;
        BindInput.MULTI_LAST_MS[action] = 0L;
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

    public static int keyToken(int keyCode) {
        return keyCode;
    }

    public static int mouseToken(int button) {
        return 1000 + button;
    }

    static String formatToken(int token) {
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
}
