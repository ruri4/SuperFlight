package one.ruri.superflight.client.flight.input;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.FloatBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLMouse;

/** Tracks live keyboard, mouse, and wheel state for configured flight keybinds. */
public final class BindInput {
    static final boolean[] WAS_ALL_DOWN = new boolean[MachBinds.COUNT];
    static final boolean[] WAS_KEY_DOWN = new boolean[MachBinds.COUNT];
    static final int[] MULTI_HITS = new int[MachBinds.COUNT];
    static final long[] MULTI_LAST_MS = new long[MachBinds.COUNT];
    private static final int[] WHEEL_HITS = new int[MachBinds.COUNT];

    private BindInput() {}

    public static boolean wheelBound() {
        BindStore.ensureLoaded();

        for (int action = 0; action < MachBinds.COUNT; action++) {
            if (BindStore.TYPE[action] == 0
                    && BindStore.KEYS[action].length == 1
                    && (BindStore.KEYS[action][0] == 2000 || BindStore.KEYS[action][0] == 2001)) {
                return true;
            }
        }

        return false;
    }

    public static boolean onWheel(double delta) {
        BindStore.ensureLoaded();
        if (delta == 0.0) {
            return false;
        }

        int token = delta > 0.0 ? 2000 : 2001;
        int notches = Math.max(1, (int) Math.round(Math.abs(delta)));
        boolean matched = false;

        for (int action = 0; action < MachBinds.COUNT; action++) {
            if (BindStore.TYPE[action] == 0
                    && BindStore.KEYS[action].length == 1
                    && BindStore.KEYS[action][0] == token) {
                WHEEL_HITS[action] = WHEEL_HITS[action] + notches;
                matched = true;
            }
        }

        return matched;
    }

    public static int takeWheel(int action) {
        BindStore.ensureLoaded();
        int hits = WHEEL_HITS[action];
        WHEEL_HITS[action] = 0;
        return hits;
    }

    public static void discardWheel(int action) {
        if (action >= 0 && action < MachBinds.COUNT) {
            WHEEL_HITS[action] = 0;
        }
    }

    public static void clearAxisWheel() {
        for (int action = 5; action < 13; action++) {
            WHEEL_HITS[action] = 0;
        }
    }

    public static boolean held(int action) {
        BindStore.ensureLoaded();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.gui.screen() == null && mc.getWindow() != null) {
            int[] keys = BindStore.KEYS[action];
            if (keys.length != 0 && BindStore.TYPE[action] != 2) {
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
        BindStore.ensureLoaded();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.gui.screen() == null && mc.getWindow() != null) {
            int[] keys = BindStore.KEYS[action];
            if (keys.length == 0) {
                return false;
            }

            if (BindStore.TYPE[action] != 0 || keys.length != 1 || keys[0] != 2000 && keys[0] != 2001) {
                if (BindStore.TYPE[action] == 2) {
                    boolean down = down(keys[0]);
                    boolean was = WAS_KEY_DOWN[action];
                    WAS_KEY_DOWN[action] = down;
                    if (down && !was) {
                        long now = System.currentTimeMillis();
                        boolean insideWindow =
                                MULTI_HITS[action] > 0 && now - MULTI_LAST_MS[action] <= BindStore.INTERVAL[action];
                        MULTI_HITS[action] = insideWindow ? MULTI_HITS[action] + 1 : 1;
                        MULTI_LAST_MS[action] = now;
                        if (MULTI_HITS[action] >= BindStore.PRESSES[action]) {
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
        for (int i = 0; i < MachBinds.COUNT; i++) {
            WAS_ALL_DOWN[i] = false;
            WAS_KEY_DOWN[i] = false;
            MULTI_HITS[i] = 0;
            MULTI_LAST_MS[i] = 0L;
            WHEEL_HITS[i] = 0;
        }
    }
}
