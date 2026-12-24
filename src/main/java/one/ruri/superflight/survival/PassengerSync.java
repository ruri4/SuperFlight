package one.ruri.superflight.survival;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class PassengerSync {
    private static final Logger LOG = ModLog.forClass(PassengerSync.class);

    private PassengerSync() {}

    public static List<Entity> snapshot(ServerPlayer carrier) {
        List<Entity> list = new ArrayList<>();
        if (carrier == null) {
            return list;
        }

        collectPassengers(carrier, list);
        return list;
    }

    private static void collectPassengers(Entity vehicle, List<Entity> out) {
        for (Entity passenger : vehicle.getPassengers()) {
            if (passenger != vehicle && !out.contains(passenger)) {
                out.add(passenger);
                collectPassengers(passenger, out);
            }
        }
    }

    public static void moveWithCarrier(
            ServerPlayer carrier,
            ServerLevel level,
            List<Entity> passengers,
            double x,
            double y,
            double z,
            float yaw,
            float pitch,
            boolean sendTeleport) {
        if (carrier != null && level != null && passengers != null) {
            int playerCount = 0;

            for (Entity p : passengers) {
                if (p instanceof ServerPlayer) {
                    playerCount++;
                }
            }

            LOG.debug(
                    "passenger sync: moving {} riding passenger(s) ({} player(s)) with {} to {},{},{} teleport={}",
                    new Object[] {
                        passengers.size(),
                        playerCount,
                        carrier.getName().getString(),
                        String.format(Locale.ROOT, "%.1f", x),
                        String.format(Locale.ROOT, "%.1f", y),
                        String.format(Locale.ROOT, "%.1f", z),
                        sendTeleport
                    });

            for (Entity passenger : passengers) {
                if (passenger != null && passenger != carrier && !passenger.isRemoved()) {
                    try {
                        if (passenger instanceof ServerPlayer player) {
                            if (player.isFallFlying()) {
                                player.stopFallFlying();
                            }

                            player.setDeltaMovement(0.0, 0.0, 0.0);
                            player.fallDistance = 0.0F;
                            if (sendTeleport) {
                                player.connection.teleport(x, y, z, yaw, pitch);
                            } else {
                                player.setPos(x, y, z);
                                player.setYRot(yaw);
                                player.setXRot(pitch);
                            }

                            resetMoveBookkeeping(player, x, y, z);
                            level.getChunkSource().move(player);
                        } else {
                            passenger.setDeltaMovement(0.0, 0.0, 0.0);
                            passenger.fallDistance = 0.0F;
                            passenger.setPos(x, y, z);
                            passenger.setYRot(yaw);
                            passenger.setXRot(pitch);
                        }
                    } catch (RuntimeException error) {
                        LOG.debug(
                                "passenger move failed for {}: {}",
                                carrier.getName().getString(),
                                error.toString());
                    }
                }
            }
        }
    }

    public static void resetMoveBookkeeping(ServerPlayer player, double x, double y, double z) {
        if (player != null && player.connection != null) {
            Object listener = player.connection;
            resetMoveField(listener, x, "f_9753_", "firstGoodX");
            resetMoveField(listener, y, "f_9754_", "firstGoodY");
            resetMoveField(listener, z, "f_9755_", "firstGoodZ");
            resetMoveField(listener, x, "f_9756_", "lastGoodX");
            resetMoveField(listener, y, "f_9757_", "lastGoodY");
            resetMoveField(listener, z, "f_9758_", "lastGoodZ");
        }
    }

    private static void resetMoveField(Object target, double value, String srg, String official) {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (String name : new String[] {srg, official}) {
                try {
                    Field field = type.getDeclaredField(name);
                    field.setAccessible(true);
                    field.setDouble(target, value);
                    return;
                } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                    LOG.trace("move bookkeeping field {} not found on {}: {}", name, type.getName(), error.toString());
                }
            }
        }
    }
}
