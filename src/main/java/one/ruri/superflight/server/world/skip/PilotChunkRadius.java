package one.ruri.superflight.server.world.skip;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;

public final class PilotChunkRadius {
    public static TicketType PILOT_LOAD_TICKET;
    public static TicketType PILOT_SIM_TICKET;
    private static final Map<ServerPlayer, Integer> ACTIVE = Collections.synchronizedMap(new IdentityHashMap<>());
    private static volatile boolean suppressIntegratedViewSync;

    private PilotChunkRadius() {}

    public static void registerTickets() {
        if (PILOT_LOAD_TICKET == null) {
            PILOT_LOAD_TICKET = Registry.register(
                    BuiltInRegistries.TICKET_TYPE,
                    Identifier.fromNamespaceAndPath("superflight", "pilot_load"),
                    new TicketType(0L, TicketType.FLAG_LOADING));
        }
        if (PILOT_SIM_TICKET == null) {
            PILOT_SIM_TICKET = Registry.register(
                    BuiltInRegistries.TICKET_TYPE,
                    Identifier.fromNamespaceAndPath("superflight", "pilot_sim"),
                    new TicketType(0L, TicketType.FLAG_SIMULATION | TicketType.FLAG_KEEP_DIMENSION_ACTIVE));
        }
    }

    public static void set(ServerPlayer player, int radius) {
        if (player != null) {
            ACTIVE.put(player, Math.max(2, radius));
        }
    }

    public static void clear(ServerPlayer player) {
        if (player != null) {
            ACTIVE.remove(player);
        }
    }

    public static boolean active(ServerPlayer player) {
        return player != null && ACTIVE.get(player) != null;
    }

    public static int radius(ServerPlayer player) {
        if (player == null) {
            return 0;
        }

        Integer radius = ACTIVE.get(player);
        return radius == null ? 0 : radius;
    }

    public static int orGlobal(ServerPlayer player, int globalRadius) {
        int radius = radius(player);
        return radius > 0 ? radius : globalRadius;
    }

    public static void setSuppressIntegratedViewSync(boolean suppress) {
        suppressIntegratedViewSync = suppress;
    }

    public static boolean isSuppressIntegratedViewSync() {
        return suppressIntegratedViewSync;
    }
}
