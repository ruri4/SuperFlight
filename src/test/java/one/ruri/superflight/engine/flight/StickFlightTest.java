package one.ruri.superflight.engine.flight;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import one.ruri.superflight.engine.flight.StickFlight.Controls;
import one.ruri.superflight.engine.flight.StickFlight.Engine;
import one.ruri.superflight.engine.flight.StickFlight.Handling;
import one.ruri.superflight.engine.flight.StickFlight.Step;
import one.ruri.superflight.engine.flight.StickFlight.Surroundings;
import org.junit.jupiter.api.Test;

class StickFlightTest {
    private static final double TOLERANCE = 1.0E-6;
    private static final int MINUTE = 1200;
    private static final Vector NORTH = new Vector(0.0, 0.0, -1.0);
    private static final Handling HANDLING = new Handling(0.2, 0.985, 0.01, 1.0);
    private static final Surroundings NO_GRAVITY = new Surroundings(0.0, 1.0);
    private static final Controls FREE = new Controls(false, false, DownshiftEnvelope.NONE);

    private static Airframe airframe(double speedLimit, boolean supersonic) {
        return new Airframe(
                45.0,
                0.0032497,
                1.0,
                new Airframe.Thrust(0.0175, 1400.0, 5853.0, 45761.0),
                new Airframe.Gears(4.4444, 5.0, 10.0, 30.0, 17.5, 0.0, 857.5),
                speedLimit,
                supersonic);
    }

    private static Engine engine(int stage, double throttle) {
        return new Engine(stage, throttle, throttle > 0.0, false, false, 0.0, 0.0);
    }

    private static double fly(double speed, int ticks, Airframe airframe, Engine engine, Surroundings surroundings) {
        Vector velocity = NORTH.scale(speed);
        for (int i = 0; i < ticks; i++) {
            velocity = StickFlight.advance(velocity, NORTH, airframe, engine, FREE, HANDLING, surroundings)
                    .velocity();
        }
        return velocity.length();
    }

    @Test
    void fullThrottleReachesEachStageCeiling() {
        Airframe airframe = airframe(0.0, true);
        for (int stage = Airframe.CRUISE; stage <= Airframe.MAX; stage++) {
            double speed = fly(1.0, 3 * MINUTE, airframe, engine(stage, 1.0), NO_GRAVITY);
            // Drag is applied after thrust, so level flight settles up to one tick of thrust below the ceiling.
            assertEquals(airframe.ceiling(stage), speed, airframe.acceleration(stage) + TOLERANCE);
        }
    }

    @Test
    void lockedSupersonicFlightStaysBelowMachOne() {
        double speed = fly(1.0, 3 * MINUTE, airframe(0.0, false), engine(Airframe.PUSH, 1.0), NO_GRAVITY);
        assertTrue(speed < Airframe.MACH_ONE);
    }

    @Test
    void absoluteLimitHoldsEveryStage() {
        double speed = fly(1.0, 3 * MINUTE, airframe(12.0, true), engine(Airframe.MAX, 1.0), NO_GRAVITY);
        assertEquals(12.0, speed, TOLERANCE);
    }

    @Test
    void coastingEndsAtTheNormalTopSpeed() {
        Airframe airframe = airframe(0.0, true);
        Engine idle = engine(Airframe.MAX, 0.0);
        double top = airframe.normalTop(Airframe.MAX);
        double thick = fly(300.0, 20, airframe, idle, NO_GRAVITY);
        double thin = fly(300.0, 20, airframe, idle, new Surroundings(0.0, 0.1));
        assertTrue(top < thick && thick < thin && thin < 300.0);
    }

    @Test
    void brakingEndsTheFlight() {
        Controls braking = new Controls(true, false, DownshiftEnvelope.NONE);
        Step step = new Step(NORTH.scale(10.0), 0.0, false, false);
        int ticks = 0;
        while (!step.stopped() && ticks < MINUTE) {
            step = StickFlight.advance(
                    step.velocity(),
                    NORTH,
                    airframe(0.0, true),
                    engine(Airframe.PUSH, 0.0),
                    braking,
                    HANDLING,
                    NO_GRAVITY);
            ticks++;
        }
        assertTrue(step.stopped());
        assertEquals(Vector.ZERO, step.velocity());
    }

    @Test
    void downshiftSlowsInStepsToTheLowerCeiling() {
        double envelope = DownshiftEnvelope.start(20.0, 17.0);
        double first = DownshiftEnvelope.next(envelope, 20.0, 17.0, 0.5);
        assertEquals(19.5, first, TOLERANCE);
        double current = first;
        for (int i = 0; i < 5; i++) {
            current = DownshiftEnvelope.next(current, current, 17.0, 0.5);
        }
        assertEquals(DownshiftEnvelope.NONE, current);
    }

    @Test
    void hoverSettlesAtHoverSpeedAndStops() {
        HoverFlight.Keys diagonal = new HoverFlight.Keys(1.0, 1.0, 1.0);
        HoverFlight.Keys released = new HoverFlight.Keys(0.0, 0.0, 0.0);
        Vector velocity = Vector.ZERO;
        for (int i = 0; i < 100; i++) {
            velocity = HoverFlight.advance(velocity, diagonal, 30.0, 1.04);
        }
        assertEquals(1.04, velocity.length(), TOLERANCE);
        for (int i = 0; i < 100; i++) {
            velocity = HoverFlight.advance(velocity, released, 30.0, 1.04);
        }
        assertEquals(Vector.ZERO, velocity);
    }

    @Test
    void borderDashNeedsRoomAndCoversTheRun() {
        BorderRun.Bounds bounds = new BorderRun.Bounds(-10000.0, 10000.0, -10000.0, 10000.0);
        double distance = BorderRun.distance(0.0, 4000.0, 0.0, bounds);
        assertEquals(6000.0, distance, TOLERANCE);
        assertTrue(BorderRun.longEnough(distance));
        assertFalse(BorderRun.longEnough(3999.0));
        double acceleration = BorderRun.acceleration(4000.0, 100.0, 10.0);
        assertEquals(4000.0 * BorderRun.LENGTH_MARGIN, 100.0 * 10.0 + 0.5 * acceleration * 100.0, TOLERANCE);
    }
}
