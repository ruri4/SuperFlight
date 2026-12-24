package one.ruri.superflight.client.world;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

final class PeerChunkCache {
    private static final long READY_TTL_NS = 2_000_000_000L;
    private static final long NOT_READY_TTL_NS = 500_000_000L;
    private static final long QUERY_RETRY_NS = 1_000_000_000L;
    private static final long QUERY_EXPIRE_NS = 3_000_000_000L;
    private static final int QUERY_BUDGET_PER_TICK = 8;
    private static final int MAX_CACHED = 4096;

    private final Map<Long, Boolean> chunkReady = new HashMap<>();
    private final Map<Long, Long> chunkReadyAt = new HashMap<>();
    private final Set<Long> chunkQueryInFlight = new HashSet<>();
    private final Map<Long, Long> chunkQuerySentAt = new HashMap<>();
    private int queryBudget;

    boolean isKnownReady(long key) {
        return Boolean.TRUE.equals(chunkReady.get(key));
    }

    Boolean freshReady(long key, long now) {
        Boolean cached = chunkReady.get(key);
        Long at = chunkReadyAt.get(key);
        if (cached == null || at == null) {
            return null;
        }
        long ttl = cached ? READY_TTL_NS : NOT_READY_TTL_NS;
        return now - at < ttl ? cached : null;
    }

    void storeReply(long key, boolean ready) {
        chunkQueryInFlight.remove(key);
        chunkQuerySentAt.remove(key);
        if (chunkReady.size() > MAX_CACHED) {
            chunkReady.clear();
            chunkReadyAt.clear();
        }
        chunkReady.put(key, ready);
        chunkReadyAt.put(key, System.nanoTime());
    }

    boolean tryMarkQuery(long key) {
        if (chunkQueryInFlight.contains(key)) {
            return false;
        }
        markQuery(key, System.nanoTime());
        return true;
    }

    boolean canSendQuery(long key, long now) {
        if (chunkQueryInFlight.contains(key) || queryBudget <= 0) {
            return false;
        }
        Long sentAt = chunkQuerySentAt.get(key);
        return sentAt == null || now - sentAt > QUERY_RETRY_NS;
    }

    void markBudgetedQuery(long key, long now) {
        queryBudget--;
        markQuery(key, now);
    }

    void expireQueries(long now) {
        chunkQueryInFlight.removeIf(key -> {
            Long sentAt = chunkQuerySentAt.get(key);
            return sentAt != null && now - sentAt > QUERY_EXPIRE_NS;
        });
    }

    void refillBudget() {
        queryBudget = QUERY_BUDGET_PER_TICK;
    }

    void clear() {
        chunkReady.clear();
        chunkReadyAt.clear();
        chunkQueryInFlight.clear();
        chunkQuerySentAt.clear();
        queryBudget = 0;
    }

    private void markQuery(long key, long now) {
        chunkQueryInFlight.add(key);
        chunkQuerySentAt.put(key, now);
    }
}
