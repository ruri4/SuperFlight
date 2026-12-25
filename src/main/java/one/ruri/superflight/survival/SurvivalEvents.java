package one.ruri.superflight.survival;

import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.item.MachDriveItem;
import one.ruri.superflight.survival.network.SurvivalNetwork;
import one.ruri.superflight.survival.operator.OperatorCheat;
import one.ruri.superflight.survival.operator.OperatorControls;
import one.ruri.superflight.survival.player.MachCoreData;
import one.ruri.superflight.survival.player.MachPlayerData;
import org.slf4j.Logger;

public final class SurvivalEvents {
    private static final Logger LOG = ModLog.forClass(SurvivalEvents.class);
    private static final Map<UUID, ItemStack> KEPT_CORES = new HashMap<>();
    private static final Map<UUID, CompoundTag> DEATH_LOGS = new HashMap<>();

    private SurvivalEvents() {}

    public static void onServerTick(MinecraftServer server) {
        if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                ItemStack worn = MachCoreData.wornCore(player);
                boolean offlineBefore = !worn.isEmpty() && MachCoreData.offline(worn);
                double burstBefore = worn.isEmpty() ? 0.0 : MachCoreData.burstFuel(worn) + MachCoreData.burstHeat(worn);
                OperatorControls.tick(player);
                SurvivalEngine.tick(player);
                ItemStack after = MachCoreData.wornCore(player);
                boolean offlineAfter = !after.isEmpty() && MachCoreData.offline(after);
                double burstAfter =
                        after.isEmpty() ? 0.0 : MachCoreData.burstFuel(after) + MachCoreData.burstHeat(after);
                boolean burstCharging = burstAfter > 0.0 || burstBefore > 0.0;
                if (offlineBefore != offlineAfter || burstCharging || player.tickCount % 10 == 0) {
                    SurvivalNetwork.send(player);
                }
            }
        }
    }

    public static void onLogin(ServerPlayer player) {
        if (player != null) {
            SurvivalNetwork.send(player);
        }
    }

    public static void onLogout(ServerPlayer player) {
        if (player != null) {
            SurvivalReports.clear(player);
            OperatorControls.clear(player);
        }
    }

    public static void onClone(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean wasDeath) {
        MachPlayerData.copy(oldPlayer, newPlayer);
        CompoundTag saved = DEATH_LOGS.remove(newPlayer.getUUID());
        if (saved != null && !MachPlayerData.hasLog(newPlayer)) {
            MachPlayerData.restore(newPlayer, saved);
            LOG.debug("restored the flight log snapshot after death (deaths keep the log)");
        }

        LOG.debug("pilot data carried over the player clone (death={}, mk={})", wasDeath, MachPlayerData.mk(newPlayer));

        if (wasDeath) {
            ItemStack kept = KEPT_CORES.remove(newPlayer.getUUID());
            if (kept != null && !kept.isEmpty()) {
                newPlayer.setItemSlot(EquipmentSlot.CHEST, kept);
            }
        }
    }

    public static boolean shouldCancelDamage(LivingEntity entity, DamageSource source, float amount) {
        boolean impact = source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.FLY_INTO_WALL);
        if (impact && entity instanceof ServerPlayer pilot && OperatorControls.active(pilot, OperatorCheat.CRASH)) {
            return true;
        }
        if (entity instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
            ItemStack core = MachCoreData.wornCore(player);
            if (!core.isEmpty() && !MachCoreData.offline(core)) {
                if (impact) {
                    return true;
                }
            }
        }

        return false;
    }

    public static boolean shouldCancelFall(LivingEntity entity, float distance) {
        if (entity instanceof ServerPlayer pilot && OperatorControls.active(pilot, OperatorCheat.CRASH)) {
            return true;
        }
        if (entity instanceof ServerPlayer player && !player.isCreative() && !player.isSpectator()) {
            ItemStack core = MachCoreData.wornCore(player);
            if (!core.isEmpty() && !MachCoreData.offline(core)) {
                return true;
            }
        }

        return false;
    }

    public static void onLivingDeath(LivingEntity entity, DamageSource source) {
        if (entity instanceof ServerPlayer player) {
            DEATH_LOGS.put(player.getUUID(), MachPlayerData.snapshot(player));
            if (SurvivalConfig.survivalEnabled() && !player.isCreative()) {
                ItemStack core = MachCoreData.wornCore(player);
                if (!core.isEmpty()) {
                    if (MachCoreData.offline(core)) {
                        MachPlayerData.count(player, MachPlayerData.Counter.CRASH);
                    }

                    boolean keepInventory = player.level().getGameRules().get(GameRules.KEEP_INVENTORY);
                    if (!keepInventory) {
                        boolean chestCore =
                                player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof MachDriveItem;
                        if (!SurvivalConfig.dropCoreOnDeath() && chestCore) {
                            KEPT_CORES.put(player.getUUID(), core.copy());
                            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                        } else {
                            MachCoreData.clearConsumables(core);
                            MachCoreData.setOffline(core, false);
                            MachPlayerData.count(player, MachPlayerData.Counter.CORE_LOST);
                        }
                    }
                }
            }
        }
    }
}
