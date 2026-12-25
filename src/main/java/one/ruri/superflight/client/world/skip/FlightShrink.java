package one.ruri.superflight.client.world.skip;

import one.ruri.superflight.client.world.bridge.ServerBridge;

final class FlightShrink {
    private static final int MAX_LEVEL_AGE_TICKS = 100000;
    private static final int SHRINK_MIN_LEVEL_AGE_TICKS = 1200;
    private static final int MAX_SHRINK_SETTLE_TICKS = 200;
    private static final int SERVER_SHRINK_SETTLE_TICKS = 40;
    private static final int MIN_SHRINK_SETTLE_TICKS = 10;
    private static final long SHRINK_TIMEOUT_MS = 3000L;

    private static int levelAgeTicks;
    private static int shrinkSettleTicks;
    private static long flightShrinkStartedMs;
    private static boolean flightShrinkAbandoned;

    private FlightShrink() {}

    static void onNewLevel() {
        levelAgeTicks = 0;
    }

    static void ageLevel() {
        if (levelAgeTicks < MAX_LEVEL_AGE_TICKS) {
            levelAgeTicks++;
        }
    }

    static void begin() {
        flightShrinkStartedMs = System.currentTimeMillis();
        flightShrinkAbandoned = false;
    }

    static void countSettled(ServerBridge bridge) {
        if (!SkipState.positionHeld() || !ServerClock.settled(bridge)) {
            shrinkSettleTicks = 0;
        } else if (shrinkSettleTicks < MAX_SHRINK_SETTLE_TICKS) {
            shrinkSettleTicks++;
        }
    }

    static boolean serverSettled() {
        return shrinkSettleTicks >= SERVER_SHRINK_SETTLE_TICKS;
    }

    static boolean allowedAtStart() {
        return levelAgeTicks >= SHRINK_MIN_LEVEL_AGE_TICKS && shrinkSettleTicks >= MIN_SHRINK_SETTLE_TICKS;
    }

    static boolean allowedForClient(boolean serverShrunk) {
        return shrinkSettleTicks >= MIN_SHRINK_SETTLE_TICKS
                && (levelAgeTicks >= SHRINK_MIN_LEVEL_AGE_TICKS || serverShrunk);
    }

    static boolean tooLate() {
        return flightShrinkStartedMs > 0L && System.currentTimeMillis() - flightShrinkStartedMs > SHRINK_TIMEOUT_MS;
    }

    static boolean abandoned() {
        return flightShrinkAbandoned;
    }

    static void abandon() {
        flightShrinkAbandoned = true;
    }

    static void reset() {
        shrinkSettleTicks = 0;
        flightShrinkStartedMs = 0L;
        flightShrinkAbandoned = false;
    }
}
