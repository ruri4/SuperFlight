package one.ruri.superflight.survival;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.engine.survival.SurvivalTick;

public final class SurvivalEngine {
    private SurvivalEngine() {}

    public static void tick(ServerPlayer player) {
        if (SurvivalConfig.survivalEnabled() && !player.isCreative() && !player.isSpectator()) {
            ItemStack core = MachCoreData.wornCore(player);
            if (core.isEmpty()) {
                MachPlayerData.clearLastPos(player);
            } else {
                MachCoreData.initialise(core, player);
                tickCore(player, core);
            }
        }
    }

    private static void tickCore(ServerPlayer player, ItemStack core) {
        boolean logFlight = MachPlayerData.logEnabled(player);
        SurvivalReports.Report report = SurvivalReports.get(player);
        SurvivalTick.Flight flight = flight(player, report);
        SurvivalTick.Core before = MachCoreData.read(core);
        SurvivalTick.Core charged = before;
        if (flight.flying() || flight.hovering()) {
            if (flight.flying() && report != null) {
                charged = withIgnitions(player, before, logFlight);
            }

            if (logFlight) {
                logFlightTick(player, report, flight);
            }
        } else {
            MachPlayerData.resetSession(player);
            MachPlayerData.clearLastPos(player);
        }

        // Block and biome lookups can load chunks, so they only run while the drive cools.
        SurvivalTick.Climate climate =
                SurvivalTick.engineWorking(before, flight.thrust()) ? SurvivalTick.Climate.NEUTRAL : climate(player);
        SurvivalTick.Core after =
                SurvivalTick.advance(charged, upgrades(player), flight, climate, rates(), overrides(player));
        if (logFlight && after.offline() && !before.offline()) {
            MachPlayerData.count(player, MachPlayerData.Counter.OVERHEAT);
        }

        MachPlayerData.addFuelBurned(player, Math.max(0.0, before.fuel() - after.fuel()));
        MachCoreData.write(core, before, after);
    }

    private static SurvivalTick.Flight flight(ServerPlayer player, SurvivalReports.Report report) {
        boolean nether = player.level().dimension() == Level.NETHER;
        if (report == null) {
            double speed = player.getDeltaMovement().length();
            return new SurvivalTick.Flight(
                    player.isFallFlying(), false, player.onGround(), false, -1, speed, player.getY(), nether);
        }

        return new SurvivalTick.Flight(
                report.flying(),
                report.hover(),
                player.onGround(),
                report.thrust(),
                report.stage(),
                report.speed(),
                player.getY(),
                nether);
    }

    private static SurvivalTick.Core withIgnitions(ServerPlayer player, SurvivalTick.Core core, boolean logFlight) {
        SurvivalTick.Core charged = core;
        if (SurvivalReports.consumeJump(player)) {
            SurvivalReports.consumeIgnition(player);
            charged = charged.withBurst(SurvivalRules.JUMP_FUEL, SurvivalRules.JUMP_HEAT);
            if (logFlight) {
                MachPlayerData.count(player, MachPlayerData.Counter.BORDER_JUMP);
            }
        } else if (SurvivalReports.consumeIgnition(player)) {
            charged = charged.withBurst(SurvivalRules.OVERDRIVE_FUEL, SurvivalRules.OVERDRIVE_HEAT);
            if (logFlight) {
                MachPlayerData.count(player, MachPlayerData.Counter.OVERDRIVE);
            }
        }

        return SurvivalReports.consumeBoost(player)
                ? charged.withBurst(SurvivalRules.BOOST_FUEL, SurvivalRules.BOOST_HEAT)
                : charged;
    }

    private static void logFlightTick(ServerPlayer player, SurvivalReports.Report report, SurvivalTick.Flight flight) {
        MachPlayerData.addFlightTick(player);
        if (MachPlayerData.sessionTicks(player) == 0L) {
            MachPlayerData.count(player, MachPlayerData.Counter.FLIGHT);
        }

        MachPlayerData.addSessionTick(player);
        double moved = player.getDeltaMovement().length();
        MachPlayerData.addStageTick(
                player, SurvivalRules.displayStage(flight.flying(), flight.hovering(), flight.stage(), moved));
        MachPlayerData.recordSpeed(player, flight.speed() * 20.0 * 3.6);
        MachPlayerData.recordAltitude(player, report != null ? report.altitude() : player.getY());
        if (report != null) {
            MachPlayerData.addMileageKm(player, Math.max(0.0, flight.speed()) / 1000.0);
        } else {
            sampleMileage(player);
        }
    }

    private static SurvivalTick.Upgrades upgrades(ServerPlayer player) {
        return new SurvivalTick.Upgrades(
                MachPlayerData.mk(player),
                MachPlayerData.track(player, SurvivalRules.TRACK_HEAT),
                MachPlayerData.track(player, SurvivalRules.TRACK_COOL),
                MachPlayerData.track(player, SurvivalRules.TRACK_FUEL),
                MachPlayerData.track(player, SurvivalRules.TRACK_RECOVERY));
    }

    private static SurvivalTick.Rates rates() {
        return new SurvivalTick.Rates(
                SurvivalConfig.fuelRateMultiplier(),
                SurvivalConfig.heatRateMultiplier(),
                SurvivalConfig.coolingMultiplier(),
                SurvivalConfig.naturalRefuelEnabled());
    }

    private static SurvivalTick.Overrides overrides(ServerPlayer player) {
        return new SurvivalTick.Overrides(
                OperatorControls.active(player, OperatorCheat.FUEL),
                OperatorControls.active(player, OperatorCheat.HEAT));
    }

    private static SurvivalTick.Climate climate(ServerPlayer player) {
        boolean water = player.isInWater();
        boolean rain = player.level().isRaining() && player.level().canSeeSky(player.blockPosition());
        return new SurvivalTick.Climate(water, !water && inPowderSnow(player), rain, coldBiome(player));
    }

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

    private static boolean coldBiome(ServerPlayer player) {
        return ((Biome) player.level().getBiome(player.blockPosition()).value()).getBaseTemperature() < 0.15F;
    }

    private static boolean inPowderSnow(ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        return player.level().getBlockState(pos).is(Blocks.POWDER_SNOW)
                || player.level().getBlockState(pos.above()).is(Blocks.POWDER_SNOW);
    }

    private static void sampleMileage(ServerPlayer player) {
        double x = player.getX();
        double z = player.getZ();
        String dimension = player.level().dimension().identifier().toString();
        if (MachPlayerData.hasLastPos(player) && dimension.equals(MachPlayerData.lastDimension(player))) {
            double dx = x - MachPlayerData.lastX(player);
            double dz = z - MachPlayerData.lastZ(player);
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > 0.0 && distance < 256.0) {
                MachPlayerData.addMileageKm(player, distance / 1000.0);
            }
        }

        MachPlayerData.setLastPos(player, x, z, dimension);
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

    public static SurvivalEngine.UpgradeResult upgradeMk(ServerPlayer player) {
        if (!SurvivalConfig.survivalEnabled()) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.RULES_DISABLED));
        }

        if (player.isCreative()) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.CREATIVE_MODE));
        }

        if (airborne(player)) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(1));
        }

        if (!MachCoreData.hasCore(player)) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(2));
        }

        int current = MachPlayerData.mk(player);
        int cap = Math.min(6, SurvivalConfig.maxMkLevel());
        if (current >= cap) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(3, 0.0, cap));
        }

        if (current >= 5 && !hasDragonEgg(player)) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(15));
        }

        if (current == 1 && !hasElytra(player)) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(16));
        }

        int xpCost = (int) Math.max(0L, Math.round(SurvivalRules.MK_XP[current] * SurvivalConfig.xpCostMultiplier()));
        if (player.experienceLevel < xpCost) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(4, xpCost, player.experienceLevel));
        }

        if (SurvivalConfig.requireBranchLevels()) {
            int[] tracks = SurvivalRules.MK_BRANCH_TRACKS[current];
            int[] levels = SurvivalRules.MK_BRANCH_LEVELS[current];

            for (int i = 0; i < tracks.length; i++) {
                int have = MachPlayerData.track(player, tracks[i]);
                if (have < levels[i]) {
                    return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.branch(tracks[i], levels[i], have));
                }
            }
        }

        List<MachCosts.ItemCost> bill = MachCosts.mkBill(current);

        for (MachCosts.ItemCost cost : bill) {
            if (count(player, cost.item()) < cost.count()) {
                return new SurvivalEngine.UpgradeResult(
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

        return new SurvivalEngine.UpgradeResult(true, SurvivalFeedback.success(8, 0.0, current + 1, -1));
    }

    public static SurvivalEngine.UpgradeResult upgradeTrack(ServerPlayer player, int track) {
        if (!SurvivalConfig.survivalEnabled()) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.RULES_DISABLED));
        }

        if (player.isCreative()) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(SurvivalFeedback.CREATIVE_MODE));
        }

        if (airborne(player)) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(1));
        }

        if (!MachCoreData.hasCore(player)) {
            return new SurvivalEngine.UpgradeResult(false, SurvivalFeedback.fail(2));
        }

        int level = MachPlayerData.track(player, track);
        if (level >= 10) {
            return new SurvivalEngine.UpgradeResult(false, new SurvivalFeedback(9, 0.0, 0.0, track, "", false));
        }

        List<MachCosts.ItemCost> bill = MachCosts.trackBill(track, level);

        for (MachCosts.ItemCost cost : bill) {
            if (count(player, cost.item()) < cost.count()) {
                return new SurvivalEngine.UpgradeResult(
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

        return new SurvivalEngine.UpgradeResult(true, SurvivalFeedback.success(10, level + 1, 0.0, track));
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
