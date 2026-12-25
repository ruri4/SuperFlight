package one.ruri.superflight.client.flight.input;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Type;

/** Formats display labels, binding descriptions, and action names for flight keybinds. */
public final class BindLabels {
    private BindLabels() {}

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
        BindStore.ensureLoaded();
        int[] keys = BindStore.KEYS[action];
        if (keys.length == 0) {
            return "UNBOUND";
        }

        return switch (BindStore.TYPE[action]) {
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
            case 2 -> label(keys[0]) + " ×" + BindStore.PRESSES[action] + " / " + BindStore.INTERVAL[action] + "ms";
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
}
