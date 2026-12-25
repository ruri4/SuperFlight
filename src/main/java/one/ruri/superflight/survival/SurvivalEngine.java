package one.ruri.superflight.survival;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import one.ruri.superflight.config.SurvivalConfig;
import one.ruri.superflight.engine.survival.SurvivalRules;
import one.ruri.superflight.engine.survival.SurvivalTick;
import one.ruri.superflight.survival.operator.OperatorCheat;
import one.ruri.superflight.survival.operator.OperatorControls;
import one.ruri.superflight.survival.player.MachCoreData;
import one.ruri.superflight.survival.player.MachPlayerData;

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

    private static boolean coldBiome(ServerPlayer player) {
        return player.level().getBiome(player.blockPosition()).value().getBaseTemperature() < 0.15F;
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
}
