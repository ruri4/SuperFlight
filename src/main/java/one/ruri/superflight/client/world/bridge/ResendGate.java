package one.ruri.superflight.client.world.bridge;

final class ResendGate {
    private static final long RETRY_NS = 1_000_000_000L;

    private boolean lastValue;
    private long sentAt;

    boolean pass(boolean value) {
        long now = System.nanoTime();
        if (value == this.lastValue && now - this.sentAt < RETRY_NS) {
            return false;
        }
        this.lastValue = value;
        this.sentAt = now;
        return true;
    }

    void clear() {
        this.lastValue = false;
        this.sentAt = 0L;
    }
}
