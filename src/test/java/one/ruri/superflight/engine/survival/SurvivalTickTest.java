package one.ruri.superflight.engine.survival;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import one.ruri.superflight.engine.survival.SurvivalTick.Climate;
import one.ruri.superflight.engine.survival.SurvivalTick.Core;
import one.ruri.superflight.engine.survival.SurvivalTick.Flight;
import one.ruri.superflight.engine.survival.SurvivalTick.Overrides;
import one.ruri.superflight.engine.survival.SurvivalTick.Rates;
import one.ruri.superflight.engine.survival.SurvivalTick.Upgrades;
import org.junit.jupiter.api.Test;

class SurvivalTickTest {
    private static final double TOLERANCE = 1.0E-6;
    private static final int MINUTE = 1200;
    private static final Upgrades BASE = new Upgrades(1, 0, 0, 5, 0);
    private static final Rates NORMAL = new Rates(1.0, 1.0, 1.0, true);
    private static final Rates NO_COOLING = new Rates(1.0, 1.0, 0.0, true);
    private static final Overrides NONE = new Overrides(false, false);
    private static final Flight CRUISE = new Flight(true, false, false, true, 0, 10.0, 2000.0, false);
    private static final Flight HOVER = new Flight(false, true, false, true, 0, 0.0, 2000.0, false);
    private static final Flight FALLING = new Flight(false, false, false, false, 0, 0.0, 2000.0, false);
    private static final Flight GROUNDED = new Flight(false, false, true, false, 0, 0.0, 2000.0, false);

    private static Core core(double fuel, double heat) {
        return new Core(fuel, heat, false, 0.0, 0.0);
    }

    private static Core run(Core core, int ticks, Upgrades upgrades, Flight flight, Climate climate, Rates rates) {
        for (int i = 0; i < ticks; i++) {
            core = SurvivalTick.advance(core, upgrades, flight, climate, rates, NONE);
        }
        return core;
    }

    @Test
    void cruisingBurnsFuelAndBuildsHeat() {
        Core after = run(core(50.0, 0.0), MINUTE, BASE, CRUISE, Climate.NEUTRAL, NORMAL);
        assertEquals(47.0, after.fuel(), TOLERANCE);
        assertEquals(9.0, after.heat(), TOLERANCE);
    }

    @Test
    void supersonicCostGrowsWithSpeed() {
        double machTwo = 2.0 * SurvivalRules.MACH1_SPEED;
        assertEquals(13.0, SurvivalRules.fuelPerMinute(machTwo, false, 2), TOLERANCE);
        assertEquals(78.0, SurvivalRules.heatPerMinute(machTwo, false, 2), TOLERANCE);
    }

    @Test
    void netherAndLowAltitudeAddHeat() {
        Flight low = new Flight(true, false, false, true, 0, 10.0, 64.0, true);
        Core after = run(core(50.0, 0.0), MINUTE, BASE, low, Climate.NEUTRAL, NORMAL);
        assertEquals(9.0 * 1.5 * 1.25, after.heat(), TOLERANCE);
    }

    @Test
    void burstCostDrainsOverTime() {
        Core charged = core(50.0, 0.0).withBurst(30.0, 30.0);
        Core first = run(charged, 1, BASE, FALLING, Climate.NEUTRAL, NO_COOLING);
        assertEquals(49.4, first.fuel(), TOLERANCE);
        assertEquals(29.4, first.burstFuel(), TOLERANCE);
        Core drained = run(charged, 51, BASE, FALLING, Climate.NEUTRAL, NO_COOLING);
        assertEquals(20.0, drained.fuel(), TOLERANCE);
        assertEquals(30.0, drained.heat(), TOLERANCE);
        assertEquals(0.0, drained.burstFuel(), TOLERANCE);
    }

    @Test
    void overheatedDriveRecoversAtHalfHeat() {
        Core hot = run(core(50.0, 79.9999), 1, BASE, HOVER, Climate.NEUTRAL, NORMAL);
        assertTrue(hot.offline());
        Core cooling = run(new Core(50.0, 41.0, true, 0.0, 0.0), 1, BASE, FALLING, Climate.NEUTRAL, NORMAL);
        assertTrue(cooling.offline());
        Core recovered = run(new Core(50.0, 40.01, true, 0.0, 0.0), 1, BASE, FALLING, Climate.NEUTRAL, NORMAL);
        assertFalse(recovered.offline());
    }

    @Test
    void surroundingsSpeedUpCooling() {
        assertEquals(9.6, coolForOneSecond(Climate.NEUTRAL), TOLERANCE);
        assertEquals(6.0, coolForOneSecond(new Climate(true, false, false, false)), TOLERANCE);
        assertEquals(2.0, coolForOneSecond(new Climate(false, true, false, false)), TOLERANCE);
        assertEquals(8.0, coolForOneSecond(new Climate(false, false, true, false)), TOLERANCE);
        assertEquals(5.2, coolForOneSecond(new Climate(false, false, true, true)), TOLERANCE);
    }

    private static double coolForOneSecond(Climate climate) {
        return run(core(50.0, 10.0), 20, BASE, FALLING, climate, NORMAL).heat();
    }

    @Test
    void refuelNeedsGroundAndUpgrade() {
        Upgrades regenerating = new Upgrades(1, 0, 0, 0, 10);
        int halfHour = 30 * MINUTE;
        assertEquals(
                40.0,
                run(core(0.0, 0.0), halfHour, regenerating, GROUNDED, Climate.NEUTRAL, NORMAL)
                        .fuel(),
                TOLERANCE);
        assertEquals(
                0.0,
                run(core(0.0, 0.0), halfHour, regenerating, FALLING, Climate.NEUTRAL, NORMAL)
                        .fuel());
        assertEquals(
                0.0,
                run(core(0.0, 0.0), halfHour, BASE, GROUNDED, Climate.NEUTRAL, NORMAL)
                        .fuel());
    }

    @Test
    void fuelStopsAtZero() {
        assertEquals(
                0.0,
                run(core(0.001, 0.0), 10, BASE, CRUISE, Climate.NEUTRAL, NORMAL).fuel());
    }

    @Test
    void restingDoesNotClampHeatAboveCap() {
        Core after = run(core(50.0, 100.0), 1, BASE, FALLING, Climate.NEUTRAL, NO_COOLING);
        assertEquals(100.0, after.heat());
    }

    @Test
    void overridesKeepTankFullAndDriveCold() {
        Core after = SurvivalTick.advance(
                core(1.0, 79.9999), BASE, HOVER, Climate.NEUTRAL, NORMAL, new Overrides(true, true));
        assertEquals(61.0, after.fuel());
        assertEquals(0.0, after.heat());
        assertFalse(after.offline());
    }
}
