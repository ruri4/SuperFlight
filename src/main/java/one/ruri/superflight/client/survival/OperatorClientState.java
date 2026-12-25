package one.ruri.superflight.client.survival;

import one.ruri.superflight.survival.operator.OperatorCheat;

/** What the connected server allows the local player. Everything is unlocked until a server says otherwise. */
public final class OperatorClientState {
    private static volatile boolean operator;
    private static volatile boolean tuningLocked;
    private static volatile int cheats;

    private OperatorClientState() {}

    public static void update(boolean isOperator, boolean tuning, int cheatMask) {
        operator = isOperator;
        tuningLocked = !tuning;
        cheats = cheatMask;
    }

    public static void clear() {
        update(false, true, 0);
    }

    public static boolean operator() {
        return operator;
    }

    public static boolean tuningLocked() {
        return tuningLocked;
    }

    public static boolean cheat(OperatorCheat cheat) {
        return (cheats & cheat.mask()) != 0;
    }
}
