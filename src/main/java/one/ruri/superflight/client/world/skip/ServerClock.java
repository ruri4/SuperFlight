package one.ruri.superflight.client.world.skip;

import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.world.bridge.ServerBridge;
import org.slf4j.Logger;

final class ServerClock {
    private static final Logger LOG = ModLog.forClass(ServerClock.class);
    private static final long NANOS_PER_MS = 1_000_000L;
    private static final long MAX_SERVER_TICK_MS = 5000L;
    private static final long SLOW_SERVER_TICK_MS = 60L;
    private static final long SLOW_SERVER_LOG_INTERVAL_NS = 3_000_000_000L;
    private static final long SETTLED_TICK_MS = 120L;
    private static final long SETTLED_AGE_MS = 150L;

    private static volatile long lastServerTickMs;
    private static volatile long lastServerTickEndNs;
    private static volatile boolean clockValid;
    private static volatile long pauseStartedNs;
    private static volatile long pauseEndedNs;
    private static long lastSlowServerLogNs;

    private ServerClock() {}

    static void observePause(boolean paused) {
        long now = System.nanoTime();
        if (paused) {
            if (pauseStartedNs == 0L) {
                pauseStartedNs = now;
            }
            clockValid = false;
            return;
        }
        if (pauseStartedNs != 0L) {
            pauseStartedNs = 0L;
            pauseEndedNs = now;
        }
    }

    static void markServerTick() {
        long now = System.nanoTime();
        if (pauseStartedNs != 0L) {
            lastServerTickEndNs = now;
            lastServerTickMs = 0L;
            clockValid = false;
            return;
        }
        if (lastServerTickEndNs != 0L && lastServerTickEndNs < pauseEndedNs) {
            lastServerTickEndNs = now;
            lastServerTickMs = 0L;
            clockValid = false;
            pauseEndedNs = 0L;
            return;
        }
        if (lastServerTickEndNs != 0L) {
            long ms = (now - lastServerTickEndNs) / NANOS_PER_MS;
            lastServerTickMs = Math.min(ms, MAX_SERVER_TICK_MS);
            if (ms >= SLOW_SERVER_TICK_MS && now - lastSlowServerLogNs > SLOW_SERVER_LOG_INTERVAL_NS) {
                lastSlowServerLogNs = now;
                LOG.debug("slow server tick {} ms", ms);
            }
        } else {
            lastServerTickMs = 0L;
        }
        clockValid = true;
        lastServerTickEndNs = now;
    }

    static boolean settled(ServerBridge bridge) {
        long peerAge = bridge.observedServerTickAgeMs();
        if (peerAge >= 0L) {
            long peerTick = bridge.observedServerTickMs();
            return peerAge <= SETTLED_AGE_MS && (peerTick < 0L || peerTick <= SETTLED_TICK_MS);
        }
        if (!clockValid || lastServerTickMs > SETTLED_TICK_MS) {
            return false;
        }
        return (System.nanoTime() - lastServerTickEndNs) / NANOS_PER_MS <= SETTLED_AGE_MS;
    }
}
