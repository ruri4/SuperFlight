package one.ruri.superflight.survival;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class BodyGuard {
    private static final Logger LOG = ModLog.forClass(BodyGuard.class);
    private static final int LEASE_TICKS = 200;
    private static final int SWEEP_INTERVAL_TICKS = 20;
    private static final Map<UUID, Long> PROTECTED_UNTIL = new HashMap<>();
    private static final Map<UUID, Long> DAMAGE_ONLY_UNTIL = new HashMap<>();
    private static final Map<UUID, Boolean> PREVIOUS_NO_GRAVITY = new HashMap<>();
    private static long serverTicks;

    private BodyGuard() {}

    public static void protect(ServerPlayer player, boolean on) {
        if (player != null) {
            UUID id = player.getUUID();
            if (on) {
                boolean fresh = PROTECTED_UNTIL.put(id, serverTicks + 200L) == null;
                if (fresh) {
                    PREVIOUS_NO_GRAVITY.put(id, player.isNoGravity());
                    player.setPermanentlyInvulnerable(true);
                    keepParked(player);
                    LOG.debug(
                            "body guard on for {} (the server copy is frozen during the chunk skip)",
                            player.getName().getString());
                } else {
                    keepParked(player);
                }
            } else if (PROTECTED_UNTIL.remove(id) != null) {
                releaseParking(player);
                if (player.isInvulnerable()) {
                    player.setPermanentlyInvulnerable(false);
                }

                LOG.debug("body guard off for {}", player.getName().getString());
            }
        }
    }

    private static void keepParked(ServerPlayer player) {
        if (!player.isNoGravity()) {
            player.setNoGravity(true);
        }

        if (!player.isFallFlying()) {
            player.startFallFlying();
        }

        if (player.onGround()) {
            player.setPos(player.getX(), player.getY() + 1.5, player.getZ());
            player.setOnGround(false);
        }

        player.fallDistance = 0.0F;
        if (player.getDeltaMovement().lengthSqr() > 1.0E-6) {
            player.setDeltaMovement(Vec3.ZERO);
        }
    }

    private static void releaseParking(ServerPlayer player) {
        Boolean previous = PREVIOUS_NO_GRAVITY.remove(player.getUUID());
        if (previous != null && player.isNoGravity() != previous) {
            player.setNoGravity(previous);
        }
    }

    public static void protectDamageOnly(ServerPlayer player, boolean on) {
        if (player != null) {
            UUID id = player.getUUID();
            if (on) {
                DAMAGE_ONLY_UNTIL.put(id, serverTicks + 200L);
            } else {
                DAMAGE_ONLY_UNTIL.remove(id);
            }
        }
    }

    public static boolean isProtected(ServerPlayer player) {
        if (player == null) {
            return false;
        }

        UUID id = player.getUUID();
        Long until = PROTECTED_UNTIL.get(id);
        if (until != null && until > serverTicks) {
            return true;
        }

        Long damageOnlyUntil = DAMAGE_ONLY_UNTIL.get(id);
        return damageOnlyUntil != null && damageOnlyUntil > serverTicks;
    }

    public static void onServerTick(MinecraftServer server) {
        serverTicks++;
        if (!PROTECTED_UNTIL.isEmpty() || !DAMAGE_ONLY_UNTIL.isEmpty()) {
            if (server != null) {
                Iterator<Entry<UUID, Long>> park = PROTECTED_UNTIL.entrySet().iterator();

                while (park.hasNext()) {
                    ServerPlayer player =
                            server.getPlayerList().getPlayer(park.next().getKey());
                    if (player != null) {
                        keepParked(player);
                    }
                }

                if (serverTicks % 20L == 0L) {
                    park = PROTECTED_UNTIL.entrySet().iterator();

                    while (park.hasNext()) {
                        Entry<UUID, Long> entry = park.next();
                        if (entry.getValue() <= serverTicks) {
                            park.remove();
                            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                            if (player != null) {
                                releaseParking(player);
                                if (player.isInvulnerable()) {
                                    player.setPermanentlyInvulnerable(false);
                                }

                                LOG.info(
                                        "body guard expired for {} (no refresh from the client)",
                                        player.getName().getString());
                            }
                        }
                    }

                    DAMAGE_ONLY_UNTIL.entrySet().removeIf(entryx -> (Long) entryx.getValue() <= serverTicks);
                }
            }
        }
    }

    public static boolean shouldCancelDamage(LivingEntity entity, DamageSource source, float amount) {
        if (entity instanceof ServerPlayer player) {
            if (!source.is(DamageTypes.GENERIC_KILL)) {
                if (isProtected(player)) {
                    return true;
                }
            }
        }

        return false;
    }

    public static void onLogin(ServerPlayer player) {
        if (player != null) {
            clear(player);
        }
    }

    public static void onLogout(ServerPlayer player) {
        if (player != null) {
            clear(player);
        }
    }

    public static void onRespawn(ServerPlayer player) {
        if (player != null) {
            clear(player);
        }
    }

    private static void clear(ServerPlayer player) {
        DAMAGE_ONLY_UNTIL.remove(player.getUUID());
        if (PROTECTED_UNTIL.remove(player.getUUID()) != null) {
            releaseParking(player);
            if (player.isInvulnerable()) {
                player.setPermanentlyInvulnerable(false);
            }
        }
    }
}
