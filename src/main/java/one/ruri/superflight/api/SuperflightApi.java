package one.ruri.superflight.api;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.world.entity.player.Player;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class SuperflightApi {
    private static final Logger LOG = ModLog.forClass(SuperflightApi.class);
    private static final List<Predicate<Player>> FLIGHT_GATES = new CopyOnWriteArrayList<>();
    private static final List<ToIntFunction<Player>> TIER_PROVIDERS = new CopyOnWriteArrayList<>();
    private static final List<Consumer<Player>> FLIGHT_START = new CopyOnWriteArrayList<>();
    private static final List<Consumer<Player>> FLIGHT_STOP = new CopyOnWriteArrayList<>();
    private static final List<BiConsumer<Player, Integer>> STAGE_CHANGE = new CopyOnWriteArrayList<>();

    private SuperflightApi() {}

    public static void registerFlightGate(Predicate<Player> gate) {
        if (gate != null) {
            FLIGHT_GATES.add(gate);
        }
    }

    public static void clearFlightGates() {
        FLIGHT_GATES.clear();
    }

    public static void registerFlightTierProvider(ToIntFunction<Player> provider) {
        if (provider != null) {
            TIER_PROVIDERS.add(provider);
        }
    }

    public static void clearFlightTierProviders() {
        TIER_PROVIDERS.clear();
    }

    public static void registerFlightStartListener(Consumer<Player> listener) {
        if (listener != null) {
            FLIGHT_START.add(listener);
        }
    }

    public static void registerFlightStopListener(Consumer<Player> listener) {
        if (listener != null) {
            FLIGHT_STOP.add(listener);
        }
    }

    public static void registerStageChangeListener(BiConsumer<Player, Integer> listener) {
        if (listener != null) {
            STAGE_CHANGE.add(listener);
        }
    }

    public static void clearListeners() {
        FLIGHT_START.clear();
        FLIGHT_STOP.clear();
        STAGE_CHANGE.clear();
    }

    public static boolean externalFlightAllowed(Player player) {
        if (player == null) {
            return true;
        }

        for (Predicate<Player> gate : FLIGHT_GATES) {
            try {
                if (!gate.test(player)) {
                    return false;
                }
            } catch (Throwable error) {
                // Gates come from other mods and may throw anything.
                LOG.debug("flight gate test failed", error);
            }
        }

        return true;
    }

    public static int externalTierCap(Player player) {
        if (player != null && !TIER_PROVIDERS.isEmpty()) {
            int cap = -1;

            for (ToIntFunction<Player> provider : TIER_PROVIDERS) {
                int value;
                try {
                    value = provider.applyAsInt(player);
                } catch (Throwable error) {
                    // Tier providers come from other mods and may throw anything.
                    LOG.debug("flight tier provider failed: {}", error.toString());
                    continue;
                }

                if (value >= 0) {
                    cap = cap < 0 ? value : Math.min(cap, value);
                }
            }

            return cap;
        } else {
            return -1;
        }
    }

    public static boolean visualOnlyMode() {
        try {
            return FxConfig.SPEC.isLoaded() && !FxConfig.ENABLE_FLIGHT_PHYSICS.get();
        } catch (RuntimeException error) {
            LOG.debug("visual only mode check failed: {}", error.toString());
            return false;
        }
    }

    public static void notifyFlightStart(Player player) {
        for (Consumer<Player> listener : FLIGHT_START) {
            try {
                listener.accept(player);
            } catch (Throwable error) {
                // Start listeners come from other mods and may throw anything.
                LOG.debug("flight start listener failed", error);
            }
        }
    }

    public static void notifyFlightStop(Player player) {
        for (Consumer<Player> listener : FLIGHT_STOP) {
            try {
                listener.accept(player);
            } catch (Throwable error) {
                // Stop listeners come from other mods and may throw anything.
                LOG.debug("flight stop listener failed", error);
            }
        }
    }

    public static void notifyStageChange(Player player, int stage) {
        for (BiConsumer<Player, Integer> listener : STAGE_CHANGE) {
            try {
                listener.accept(player, stage);
            } catch (Throwable error) {
                // Stage change listeners come from other mods and may throw anything.
                LOG.debug("stage change listener failed", error);
            }
        }
    }
}
