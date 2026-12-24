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

public final class SurvivalEngine {
    private SurvivalEngine() {}

    public static void tick(ServerPlayer player) {
        if (SurvivalConfig.survivalEnabled() && !player.isCreative() && !player.isSpectator()) {
            ItemStack core = MachCoreData.wornCore(player);
            if (core.isEmpty()) {
                MachPlayerData.clearLastPos(player);
            } else {
                MachCoreData.initialise(core, player);
                boolean logFlight = MachPlayerData.logEnabled(player);
                int mk = MachPlayerData.mk(player);
                int heatLevel = MachPlayerData.track(player, 0);
                int coolLevel = MachPlayerData.track(player, 1);
                int fuelLevel = MachPlayerData.track(player, 2);
                int recoveryLevel = MachPlayerData.track(player, 3);
                double tank = SurvivalRules.tankMax(fuelLevel);
                double cap = SurvivalRules.heatCap(heatLevel);
                double fuel = MachCoreData.fuel(core);
                double heat = MachCoreData.heat(core);
                boolean offline = MachCoreData.offline(core);
                double fuelBefore = fuel;
                SurvivalReports.Report report = SurvivalReports.get(player);
                boolean flying = report != null ? report.flying() : player.isFallFlying();
                boolean hovering = report != null && report.hover();
                boolean engineWorking = report != null && report.thrust() && !offline && fuel > 0.0;
                int reportedStage = report != null ? report.stage() : -1;
                double reportSpeed = report != null
                        ? report.speed()
                        : player.getDeltaMovement().length();
                if (!flying && !hovering) {
                    MachPlayerData.resetSession(player);
                    if (SurvivalConfig.naturalRefuelEnabled() && player.onGround()) {
                        fuel = Math.min(
                                tank, fuel + SurvivalRules.naturalRefuelPerMinute(tank, recoveryLevel) / 1200.0);
                    }

                    MachPlayerData.clearLastPos(player);
                } else {
                    int stage = reportedStage >= 0 ? reportedStage : SurvivalRules.inferredStage(reportSpeed);
                    boolean throttled = hovering || engineWorking;
                    double burnSpeed = throttled ? reportSpeed : 0.0;
                    double costPerMinute = SurvivalRules.fuelPerMinute(burnSpeed, hovering, stage);
                    double fuelEfficiency = SurvivalRules.fuelEfficiency(hovering, stage, reportSpeed, mk, fuelLevel);
                    double heatEfficiency = SurvivalRules.heatEfficiency(hovering, stage, reportSpeed, mk, heatLevel);
                    double perTick = 8.333333333333334E-4;
                    fuel = Math.max(
                            0.0, fuel - costPerMinute * fuelEfficiency * perTick * SurvivalConfig.fuelRateMultiplier());
                    double heatPerMinute = SurvivalRules.heatPerMinute(burnSpeed, hovering, stage);
                    heat = Math.min(
                            cap,
                            heat
                                    + heatPerMinute
                                            * heatEfficiency
                                            * perTick
                                            * SurvivalConfig.heatRateMultiplier()
                                            * heatEnvironment(player));
                    if (flying && report != null && SurvivalReports.consumeJump(player)) {
                        SurvivalReports.consumeIgnition(player);
                        MachCoreData.addBurst(core, 30.0, 30.0);
                        if (logFlight) {
                            MachPlayerData.count(player, MachPlayerData.Counter.BORDER_JUMP);
                        }
                    } else if (flying && report != null && SurvivalReports.consumeIgnition(player)) {
                        MachCoreData.addBurst(core, 30.0, 30.0);
                        if (logFlight) {
                            MachPlayerData.count(player, MachPlayerData.Counter.OVERDRIVE);
                        }
                    }

                    if (flying && report != null && SurvivalReports.consumeBoost(player)) {
                        MachCoreData.addBurst(core, 3.0, 3.0);
                    }

                    if (logFlight) {
                        MachPlayerData.addFlightTick(player);
                        if (MachPlayerData.sessionTicks(player) == 0L) {
                            MachPlayerData.count(player, MachPlayerData.Counter.FLIGHT);
                        }

                        MachPlayerData.addSessionTick(player);
                        MachPlayerData.addStageTick(player, displayStage(flying, hovering, reportedStage, player));
                        double reportKmh = reportSpeed * 20.0 * 3.6;
                        MachPlayerData.recordSpeed(player, reportKmh);
                        MachPlayerData.recordAltitude(player, report != null ? report.altitude() : player.getY());
                        if (report != null) {
                            MachPlayerData.addMileageKm(player, Math.max(0.0, reportSpeed) / 1000.0);
                        } else {
                            sampleMileage(player);
                        }
                    }
                }

                if (!engineWorking) {
                    heat = Math.max(0.0, heat - idleCoolingPerTick(player, coolLevel));
                }

                double burstFuel = MachCoreData.burstFuel(core);
                double burstHeat = MachCoreData.burstHeat(core);
                if (burstFuel > 0.0 || burstHeat > 0.0) {
                    double fuelStep = Math.min(burstFuel, 0.6);
                    double heatStep = Math.min(burstHeat, 0.6);
                    fuel = Math.max(0.0, fuel - fuelStep);
                    heat = Math.min(cap, heat + heatStep);
                    MachCoreData.setBurst(core, burstFuel - fuelStep, burstHeat - heatStep);
                }

                if (OperatorControls.active(player, OperatorCheat.FUEL)) {
                    fuel = tank;
                }

                if (OperatorControls.active(player, OperatorCheat.HEAT)) {
                    heat = 0.0;
                }

                if (!offline && heat >= cap - 1.0E-6) {
                    offline = true;
                    if (logFlight) {
                        MachPlayerData.count(player, MachPlayerData.Counter.OVERHEAT);
                    }
                } else if (offline && heat <= 0.5 * cap) {
                    offline = false;
                }

                MachPlayerData.addFuelBurned(player, Math.max(0.0, fuelBefore - fuel));
                MachCoreData.setFuel(core, fuel);
                MachCoreData.setHeat(core, heat);
                MachCoreData.setOffline(core, offline);
            }
        }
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

    private static int displayStage(boolean flying, boolean hovering, int reportedStage, ServerPlayer player) {
        if (hovering) {
            return 0;
        } else if (!flying) {
            return 1;
        } else if (reportedStage >= 4) {
            return 5;
        } else {
            return reportedStage >= 0
                    ? Math.min(4, reportedStage + 1)
                    : Math.min(
                            4,
                            SurvivalRules.inferredStage(
                                            player.getDeltaMovement().length())
                                    + 1);
        }
    }

    private static double heatEnvironment(ServerPlayer player) {
        double environment = 1.0;
        if (player.level().dimension() == Level.NETHER) {
            environment *= 1.5;
        }

        if (player.getY() < 1000.0) {
            environment *= 1.25;
        }

        return environment;
    }

    private static double idleCoolingPerTick(ServerPlayer player, int coolLevel) {
        double environment = 1.0;
        if (player.isInWater()) {
            environment *= 10.0;
        } else if (inPowderSnow(player)) {
            environment *= 20.0;
        }

        boolean cold = coldBiome(player);
        BlockPos pos = player.blockPosition();
        if (player.level().isRaining() && player.level().canSeeSky(pos)) {
            environment *= cold ? 8.0 : 5.0;
        }

        if (cold) {
            environment *= 1.5;
        }

        double rate = SurvivalRules.coolingRate(coolLevel) * SurvivalConfig.coolingMultiplier();
        return rate * environment / 20.0;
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

        double value = SurvivalRules.fuelValue(stack);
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
