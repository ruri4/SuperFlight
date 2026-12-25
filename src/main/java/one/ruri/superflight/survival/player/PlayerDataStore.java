package one.ruri.superflight.survival.player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public final class PlayerDataStore {
    private static final Map<UUID, CompoundTag> DATA = new ConcurrentHashMap<>();

    private PlayerDataStore() {}

    public static CompoundTag get(Player player) {
        return player == null ? new CompoundTag() : DATA.computeIfAbsent(player.getUUID(), id -> new CompoundTag());
    }

    public static void set(Player player, CompoundTag tag) {
        if (player != null) {
            DATA.put(player.getUUID(), tag == null ? new CompoundTag() : tag);
        }
    }

    public static void copy(Player from, Player to, String key) {
        if (from != null && to != null) {
            get(to).put(key, get(from).getCompoundOrEmpty(key).copy());
        }
    }
}
