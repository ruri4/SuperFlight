package one.ruri.superflight.client.survival;

import one.ruri.superflight.survival.SurvivalFeedback;

public final class ClientFeedback {
    private static SurvivalFeedback feedback;
    private static long expiresAt;

    private ClientFeedback() {}

    public static void set(SurvivalFeedback result) {
        feedback = result;
        expiresAt = System.currentTimeMillis() + 4000L;
    }

    public static SurvivalFeedback get() {
        return System.currentTimeMillis() < expiresAt ? feedback : null;
    }

    public static boolean active() {
        return get() != null;
    }
}
