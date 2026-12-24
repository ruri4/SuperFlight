package one.ruri.superflight.engine.survival;

public final class SurvivalTick {
    private static final double PER_TICK = 1.0 / 1200.0;
    private static final double HEAT_EPSILON = 1.0E-6;

    private SurvivalTick() {}

    public static Core advance(
            Core core, Upgrades upgrades, Flight flight, Climate climate, Rates rates, Overrides overrides) {
        double tank = SurvivalRules.tankMax(upgrades.fuel());
        double cap = SurvivalRules.heatCap(upgrades.heat());
        boolean working = engineWorking(core, flight.thrust());
        double fuel = core.fuel();
        double heat = core.heat();
        if (flight.flying() || flight.hovering()) {
            fuel = Math.max(0.0, fuel - fuelBurn(upgrades, flight, working, rates));
            heat = Math.min(cap, heat + heatGain(upgrades, flight, working, rates));
        } else if (rates.naturalRefuel() && flight.grounded()) {
            fuel = Math.min(tank, fuel + SurvivalRules.naturalRefuelPerMinute(tank, upgrades.recovery()) / 1200.0);
        }

        if (!working) {
            heat = Math.max(0.0, heat - cooling(upgrades, climate, rates));
        }

        double fuelStep = 0.0;
        double heatStep = 0.0;
        if (core.burstFuel() > 0.0 || core.burstHeat() > 0.0) {
            fuelStep = Math.min(core.burstFuel(), SurvivalRules.BURST_FUEL_PER_TICK);
            heatStep = Math.min(core.burstHeat(), SurvivalRules.BURST_HEAT_PER_TICK);
            fuel = Math.max(0.0, fuel - fuelStep);
            heat = Math.min(cap, heat + heatStep);
        }

        fuel = overrides.fullTank() ? tank : fuel;
        heat = overrides.noHeat() ? 0.0 : heat;
        boolean offline = offlineAfter(core.offline(), heat, cap);
        return new Core(fuel, heat, offline, core.burstFuel() - fuelStep, core.burstHeat() - heatStep);
    }

    public static boolean engineWorking(Core core, boolean thrust) {
        return thrust && !core.offline() && core.fuel() > 0.0;
    }

    private static double fuelBurn(Upgrades upgrades, Flight flight, boolean working, Rates rates) {
        int stage = flight.effectiveStage();
        double perMinute = SurvivalRules.fuelPerMinute(burnSpeed(flight, working), flight.hovering(), stage);
        double efficiency =
                SurvivalRules.fuelEfficiency(flight.hovering(), stage, flight.speed(), upgrades.mk(), upgrades.fuel());
        return perMinute * efficiency * PER_TICK * rates.fuel();
    }

    private static double heatGain(Upgrades upgrades, Flight flight, boolean working, Rates rates) {
        int stage = flight.effectiveStage();
        double perMinute = SurvivalRules.heatPerMinute(burnSpeed(flight, working), flight.hovering(), stage);
        double efficiency =
                SurvivalRules.heatEfficiency(flight.hovering(), stage, flight.speed(), upgrades.mk(), upgrades.heat());
        double environment = SurvivalRules.heatEnvironment(flight.nether(), flight.height());
        return perMinute * efficiency * PER_TICK * rates.heat() * environment;
    }

    private static double burnSpeed(Flight flight, boolean working) {
        return flight.hovering() || working ? flight.speed() : 0.0;
    }

    private static double cooling(Upgrades upgrades, Climate climate, Rates rates) {
        double rate = SurvivalRules.coolingRate(upgrades.cool()) * rates.cooling();
        return rate * climate.coolingFactor() / 20.0;
    }

    private static boolean offlineAfter(boolean offline, double heat, double cap) {
        if (offline) {
            return !(heat <= SurvivalRules.OFFLINE_RECOVERY_PERCENT / 100.0 * cap);
        }

        return heat >= cap - HEAT_EPSILON;
    }

    /** Fuel and heat stored in the drive, plus one-off costs that are still draining. */
    public record Core(double fuel, double heat, boolean offline, double burstFuel, double burstHeat) {
        public Core withBurst(double fuel, double heat) {
            return new Core(this.fuel, this.heat, this.offline, this.burstFuel + fuel, this.burstHeat + heat);
        }
    }

    public record Upgrades(int mk, int heat, int cool, int fuel, int recovery) {}

    /** Speed is in blocks per tick. A negative stage means the client has not reported one. */
    public record Flight(
            boolean flying,
            boolean hovering,
            boolean grounded,
            boolean thrust,
            int stage,
            double speed,
            double height,
            boolean nether) {
        int effectiveStage() {
            return this.stage >= 0 ? this.stage : SurvivalRules.inferredStage(this.speed);
        }
    }

    public record Climate(boolean water, boolean powderSnow, boolean rain, boolean cold) {
        public static final Climate NEUTRAL = new Climate(false, false, false, false);

        double coolingFactor() {
            double factor = 1.0;
            if (this.water) {
                factor *= SurvivalRules.COOLING_WATER;
            } else if (this.powderSnow) {
                factor *= SurvivalRules.COOLING_POWDER_SNOW;
            }

            if (this.rain) {
                factor *= this.cold ? SurvivalRules.COOL_SNOW : SurvivalRules.COOL_RAIN;
            }

            return this.cold ? factor * SurvivalRules.COOL_COLD_BIOME : factor;
        }
    }

    public record Rates(double fuel, double heat, double cooling, boolean naturalRefuel) {}

    public record Overrides(boolean fullTank, boolean noHeat) {}
}
