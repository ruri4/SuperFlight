package one.ruri.superflight.client.world.skip;

enum SkipPhase {
    NORMAL(false, false),
    SKIPPING(true, true),
    RESCUING(true, true),
    COASTING(true, false),
    HANDBACK(false, false),
    TELEPORTING(true, false);

    private final boolean holdsPosition;
    private final boolean skipsTerrain;

    SkipPhase(boolean holdsPosition, boolean skipsTerrain) {
        this.holdsPosition = holdsPosition;
        this.skipsTerrain = skipsTerrain;
    }

    boolean holdsPosition() {
        return holdsPosition;
    }

    boolean skipsTerrain() {
        return skipsTerrain;
    }
}
