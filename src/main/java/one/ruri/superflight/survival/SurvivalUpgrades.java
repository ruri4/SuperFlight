package one.ruri.superflight.survival;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.survival.player.MachCoreData;
import one.ruri.superflight.survival.player.MachPlayerData;

/** Handles survival inventory charging, upgrade purchases, and material consumption. */
public final class SurvivalUpgrades {
    private SurvivalUpgrades() {}

    private static boolean airborne(ServerPlayer player) {
        SurvivalReports.Report report = SurvivalReports.get(player);
        return report == null ? player.isFallFlying() : report.flying() || report.hover();
    }

    private static boolean hasElytra(ServerPlayer player) {
        if (player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)) {
            return true;
        }

        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && stack.is(Items.ELYTRA)) {
                return true;
            }
        }

        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty() && offhand.is(Items.ELYTRA)) {
            return true;
        }

        return false;
    }

    private static boolean hasDragonEgg(ServerPlayer player) {
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && stack.is(Items.DRAGON_EGG)) {
                return true;
            }
        }

        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty() && offhand.is(Items.DRAGON_EGG)) {
            return true;
        }

        return false;
    }

    public static SurvivalFeedback chargeFromInventory(ServerPlayer player) {
        ItemStack core = MachCoreData.wornCore(player);
        if (core.isEmpty()) {
            return SurvivalFeedback.fail(2);
        }

        if (airborne(player)) {
            return SurvivalFeedback.fail(1);
        }

        MachCoreData.initialise(core, player);
        double tank = SurvivalRules.tankMax(MachPlayerData.track(player, 2));
        double fuel = Math.max(0.0, MachCoreData.fuel(core));
        double needed = tank - fuel;
        if (needed <= 1.0E-6) {
            return SurvivalFeedback.fail(12);
        }

        double gained = 0.0;
        int[] emptyBuckets = new int[1];

        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (gained >= needed) {
                break;
            }

            gained += drain(stack, needed - gained, emptyBuckets);
        }

        ItemStack offhand = player.getOffhandItem();
        if (gained < needed) {
            gained += drain(offhand, needed - gained, emptyBuckets);
        }

        if (emptyBuckets[0] > 0) {
            ItemStack buckets = new ItemStack(Items.BUCKET, emptyBuckets[0]);
            if (!player.getInventory().add(buckets)) {
                player.drop(buckets, false, Prediction.SERVER_ONLY);
            }
        }

        if (gained <= 0.0) {
            return SurvivalFeedback.fail(13);
        }

        MachCoreData.setFuel(core, Math.min(tank, fuel + gained));
        MachPlayerData.addFuelCharged(player, gained);
        return SurvivalFeedback.success(11, gained, 0.0, -1);
    }

    private static double drain(ItemStack stack, double remaining, int[] emptyBuckets) {
        if (stack.isEmpty()) {
            return 0.0;
        }

        double value = FuelItems.endurance(stack);
        if (value <= 0.0) {
            return 0.0;
        }

        boolean lavaBucket = stack.is(Items.LAVA_BUCKET);
        int used = (int) Math.min(stack.getCount(), Math.ceil(remaining / value));
        stack.shrink(used);
        if (lavaBucket) {
            emptyBuckets[0] += used;
        }

        return used * value;
    }

    public static UpgradeResult upgradeMk(ServerPlayer player) {
        if (!SurvivalConfig.survivalEnabled()) {
            return new UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.RULES_DISABLED));
        }

        if (player.isCreative()) {
            return new UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.CREATIVE_MODE));
        }

        if (airborne(player)) {
            return new UpgradeResult(false, SurvivalFeedback.fail(1));
        }

        if (!MachCoreData.hasCore(player)) {
            return new UpgradeResult(false, SurvivalFeedback.fail(2));
        }

        int current = MachPlayerData.mk(player);
        int cap = Math.min(6, SurvivalConfig.maxMkLevel());
        if (current >= cap) {
            return new UpgradeResult(false, SurvivalFeedback.fail(3, 0.0, cap));
        }

        if (current >= 5 && !hasDragonEgg(player)) {
            return new UpgradeResult(false, SurvivalFeedback.fail(15));
        }

        if (current == 1 && !hasElytra(player)) {
            return new UpgradeResult(false, SurvivalFeedback.fail(16));
        }

        int xpCost = (int) Math.max(0L, Math.round(SurvivalRules.MK_XP[current] * SurvivalConfig.xpCostMultiplier()));
        if (player.experienceLevel < xpCost) {
            return new UpgradeResult(false, SurvivalFeedback.fail(4, xpCost, player.experienceLevel));
        }

        if (SurvivalConfig.requireBranchLevels()) {
            int[] tracks = SurvivalRules.MK_BRANCH_TRACKS[current];
            int[] levels = SurvivalRules.MK_BRANCH_LEVELS[current];

            for (int i = 0; i < tracks.length; i++) {
                int have = MachPlayerData.track(player, tracks[i]);
                if (have < levels[i]) {
                    return new UpgradeResult(false, SurvivalFeedback.branch(tracks[i], levels[i], have));
                }
            }
        }

        List<MachCosts.ItemCost> bill = MachCosts.mkBill(current);

        for (MachCosts.ItemCost cost : bill) {
            if (count(player, cost.item()) < cost.count()) {
                return new UpgradeResult(
                        false,
                        SurvivalFeedback.materials(
                                BuiltInRegistries.ITEM.getKey(cost.item()).toString(),
                                cost.count(),
                                count(player, cost.item())));
            }
        }

        player.giveExperienceLevels(-xpCost);

        for (MachCosts.ItemCost cost : bill) {
            consume(player, cost.item(), cost.count());
        }

        MachPlayerData.setMk(player, current + 1);
        if (MachPlayerData.logEnabled(player)) {
            MachPlayerData.count(player, MachPlayerData.Counter.UPGRADE);
        }

        return new UpgradeResult(true, SurvivalFeedback.success(8, 0.0, current + 1, -1));
    }

    public static UpgradeResult upgradeTrack(ServerPlayer player, int track) {
        if (!SurvivalConfig.survivalEnabled()) {
            return new UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.RULES_DISABLED));
        }

        if (player.isCreative()) {
            return new UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.CREATIVE_MODE));
        }

        if (airborne(player)) {
            return new UpgradeResult(false, SurvivalFeedback.fail(1));
        }

        if (!MachCoreData.hasCore(player)) {
            return new UpgradeResult(false, SurvivalFeedback.fail(2));
        }

        int level = MachPlayerData.track(player, track);
        if (level >= 10) {
            return new UpgradeResult(false, new SurvivalFeedback(9, 0.0, 0.0, track, "", false));
        }

        List<MachCosts.ItemCost> bill = MachCosts.trackBill(track, level);

        for (MachCosts.ItemCost cost : bill) {
            if (count(player, cost.item()) < cost.count()) {
                return new UpgradeResult(
                        false,
                        SurvivalFeedback.materials(
                                BuiltInRegistries.ITEM.getKey(cost.item()).toString(),
                                cost.count(),
                                count(player, cost.item())));
            }
        }

        for (MachCosts.ItemCost cost : bill) {
            consume(player, cost.item(), cost.count());
        }

        MachPlayerData.setTrack(player, track, level + 1);
        if (MachPlayerData.logEnabled(player)) {
            MachPlayerData.count(player, MachPlayerData.Counter.UPGRADE);
        }

        return new UpgradeResult(true, SurvivalFeedback.success(10, level + 1, 0.0, track));
    }

    public static int count(ServerPlayer player, Item item) {
        int count = 0;

        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && stack.is(item)) {
                count += stack.getCount();
            }
        }

        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty() && offhand.is(item)) {
            count += offhand.getCount();
        }

        return count;
    }

    private static void consume(ServerPlayer player, Item item, int amount) {
        int left = amount;

        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (left <= 0) {
                return;
            }

            if (!stack.isEmpty() && stack.is(item)) {
                int take = Math.min(left, stack.getCount());
                stack.shrink(take);
                left -= take;
            }
        }

        if (left > 0) {
            ItemStack offhand = player.getOffhandItem();
            if (!offhand.isEmpty() && offhand.is(item)) {
                offhand.shrink(Math.min(left, offhand.getCount()));
            }
        }
    }

    public record UpgradeResult(boolean success, SurvivalFeedback feedback) {}
}
