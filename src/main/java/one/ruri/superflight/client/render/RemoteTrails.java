package one.ruri.superflight.client.render;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.FxConfig;

/** Stores and prunes contrail point ring buffers received from remote players. */
public final class RemoteTrails {
    private static final int REMOTE_POINTS = 8000;
    private static final int MAX_REMOTE_TRAILS = 8;
    static final Map<Integer, RemoteTrail> REMOTE_TRAILS = new HashMap<>();

    private RemoteTrails() {}

    public static void acceptRemoteSamples(
            int senderId, float[] points, float[] ages, int count, double senderTime, float senderLifetime) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && count > 0) {
            if (senderId != mc.player.getId() && FxConfig.SPEC.isLoaded() && FxConfig.ENABLE_CONTRAIL.get()) {
                RemoteTrail trail = REMOTE_TRAILS.get(senderId);
                if (trail == null) {
                    if (REMOTE_TRAILS.size() >= 8) {
                        evictOldestRemote();
                    }

                    trail = new RemoteTrail();
                    REMOTE_TRAILS.put(senderId, trail);
                }

                double now = mc.level.getGameTime();
                if (senderLifetime > 0.0F) {
                    trail.lifetimeSeconds = Math.max(trail.lifetimeSeconds, senderLifetime);
                }

                for (int i = 0; i < count; i++) {
                    double ageTicks = ages != null && i < ages.length ? ages[i] : 0.0;
                    double birth = senderTime > 0.0 ? senderTime - ageTicks : now - ageTicks;
                    birth = Math.min(birth, now);
                    trail.append(points[i * 3], points[i * 3 + 1], points[i * 3 + 2], birth);
                }

                trail.lastPacketTick = LocalTrail.tick;
            }
        }
    }

    private static void evictOldestRemote() {
        Integer oldest = null;
        long oldestTick = 9223372036854775807L;

        for (Entry<Integer, RemoteTrail> entry : REMOTE_TRAILS.entrySet()) {
            if (entry.getValue().lastPacketTick < oldestTick) {
                oldestTick = entry.getValue().lastPacketTick;
                oldest = entry.getKey();
            }
        }

        if (oldest != null) {
            REMOTE_TRAILS.remove(oldest);
        }
    }

    static void pruneRemoteTrails(double nowTicks) {
        Iterator<Entry<Integer, RemoteTrail>> iterator =
                REMOTE_TRAILS.entrySet().iterator();

        while (iterator.hasNext()) {
            RemoteTrail trail = iterator.next().getValue();
            double life = Math.max(LocalTrail.lifetimeSeconds(), trail.lifetimeSeconds);
            double lifetimeTicks = Math.max(20.0, life * 20.0);
            trail.prune(nowTicks, lifetimeTicks);
            if (trail.count == 0 || LocalTrail.tick - trail.lastPacketTick > (long) lifetimeTicks + 200L) {
                iterator.remove();
            }
        }
    }

    static final class RemoteTrail {
        final double[] px = new double[8000];
        final double[] py = new double[8000];
        final double[] pz = new double[8000];
        final double[] birth = new double[8000];
        final double[] cum = new double[8000];
        final int[] seed = new int[8000];
        int head;
        int count;
        double cumulative;
        int seedCounter = 1013904242;
        long lastPacketTick;
        double lifetimeSeconds;

        void append(double x, double y, double z, double birthTick) {
            double step = 0.0;
            boolean newSection = false;
            if (this.count > 0) {
                int newest = (this.head - 1 + 8000) % 8000;
                double dx = x - this.px[newest];
                double dy = y - this.py[newest];
                double dz = z - this.pz[newest];
                step = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (step > 512.0) {
                    double gap = birthTick - this.birth[newest];
                    if (gap > 6.0) {
                        newSection = true;
                        step = 0.0;
                    } else {
                        this.head = 0;
                        this.count = 0;
                        this.cumulative = 0.0;
                        step = 0.0;
                    }
                } else if (step < 0.25) {
                    return;
                }
            }

            if (this.count == 8000) {
                this.count = 7999;
            }

            this.cumulative += step;
            this.px[this.head] = x;
            this.py[this.head] = y;
            this.pz[this.head] = z;
            this.birth[this.head] = birthTick;
            this.cum[this.head] = this.cumulative;
            this.seedCounter += -1640531527;
            this.seed[this.head] = this.seedCounter;
            this.head = (this.head + 1) % 8000;
            this.count++;
        }

        double headCumAt(double timeTicks) {
            if (this.count < 1) {
                return -1.0;
            }

            int newest = (this.head - 1 + 8000) % 8000;
            if (this.birth[newest] <= timeTicks) {
                return this.cum[newest];
            }

            int idx = newest;

            for (int walked = 0; walked < this.count && this.birth[idx] > timeTicks; walked++) {
                idx = (idx - 1 + 8000) % 8000;
            }

            if (this.birth[idx] > timeTicks) {
                return -1.0;
            }

            int next = (idx + 1) % 8000;
            double span = this.birth[next] - this.birth[idx];
            double segment = this.cum[next] - this.cum[idx];
            if (!(span <= 1.0E-6) && !(segment <= 0.0)) {
                double f = (timeTicks - this.birth[idx]) / span;
                if (f < 0.0) {
                    f = 0.0;
                } else if (f > 1.0) {
                    f = 1.0;
                }

                return this.cum[idx] + segment * f;
            } else {
                return this.cum[idx];
            }
        }

        void prune(double nowTicks, double lifetimeTicks) {
            while (this.count > 0) {
                int oldest = (this.head - this.count + 8000) % 8000;
                int newest = (this.head - 1 + 8000) % 8000;
                boolean tooOld = nowTicks - this.birth[oldest] > lifetimeTicks;
                boolean tooLong = this.cum[newest] - this.cum[oldest] > 15000.0;
                if (tooOld || tooLong) {
                    this.count--;
                    continue;
                }
                break;
            }
        }
    }
}
