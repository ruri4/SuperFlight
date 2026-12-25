package one.ruri.superflight.client.world.bridge;

final class PeerServerStatus {
    private static final long STATUS_ACTIVE_NS = 40_000_000L;
    private static final long STATUS_IDLE_NS = 1_000_000_000L;
    private static final long STATUS_MAX_AGE_NS = 2_000_000_000L;

    private long statusSentAt;
    private long statusReplyAt;
    private int serverTickMs = -1;
    private int serverTickAgeMs = -1;

    boolean due(boolean flying) {
        long now = System.nanoTime();
        long period = flying ? STATUS_ACTIVE_NS : STATUS_IDLE_NS;
        if (now - this.statusSentAt < period) {
            return false;
        }
        this.statusSentAt = now;
        return true;
    }

    void store(int tickMs, int tickAgeMs) {
        this.statusReplyAt = System.nanoTime();
        this.serverTickMs = tickMs;
        this.serverTickAgeMs = tickAgeMs;
    }

    long tickMs() {
        return this.statusReplyAt == 0L ? -1L : this.serverTickMs;
    }

    long tickAgeMs() {
        if (this.statusReplyAt == 0L) {
            return -1L;
        }
        long elapsed = System.nanoTime() - this.statusReplyAt;
        return elapsed > STATUS_MAX_AGE_NS ? -1L : elapsed / 1_000_000L + Math.max(0, this.serverTickAgeMs);
    }

    void clear() {
        this.statusSentAt = 0L;
        this.statusReplyAt = 0L;
        this.serverTickMs = -1;
        this.serverTickAgeMs = -1;
    }
}
