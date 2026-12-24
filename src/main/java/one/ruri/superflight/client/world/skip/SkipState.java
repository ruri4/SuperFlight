package one.ruri.superflight.client.world.skip;

import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

final class SkipState {
    private static final Logger LOG = ModLog.forClass(SkipState.class);
    private static SkipPhase phase = SkipPhase.NORMAL;

    private SkipState() {}

    static SkipPhase phase() {
        return phase;
    }

    static boolean is(SkipPhase target) {
        return phase == target;
    }

    static boolean positionHeld() {
        return phase.holdsPosition();
    }

    static boolean skipping() {
        return phase.skipsTerrain();
    }

    static void enter(SkipPhase next, String reason) {
        if (next == phase) {
            return;
        }

        SkipPhase prev = phase;
        LOG.debug("chunk skip: {} -> {} ({})", prev, next, reason);
        phase = next;
        if (prev.skipsTerrain() && !next.skipsTerrain()) {
            SkipDecision.startCooldown();
        }
    }
}
