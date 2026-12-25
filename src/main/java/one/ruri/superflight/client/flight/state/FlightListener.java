package one.ruri.superflight.client.flight.state;

/** Called on the client thread at the moment the flight changes, before the next {@link FlightState} is published. */
public interface FlightListener {
    default void stageEntered(int stage) {}

    /** A lower stage without an entry effect, after a downshift or a survival limit. */
    default void stageLowered() {}

    /** Back to cruise, or out of the flight. Can repeat while no stage is active. */
    default void boostEnded() {}

    /** Not enough fuel or heat capacity left for the stage. */
    default void boostRefused() {}

    default void overdriveCharging() {}

    default void overdriveIgnited() {}

    default void overdriveBurning(int burnTicks, int ticksLeft) {}

    default void overdriveBurnedOut() {}

    default void overdriveCancelled() {}

    /** The countdown or burn ended early. Can repeat while OVERDRIVE is off. */
    default void overdriveStopped() {}

    default void overdriveReady() {}

    default void borderDashStarted() {}

    default void borderReached() {}

    default void autopilotEngaged() {}

    /** The pilot steered against the autopilot. */
    default void autopilotOverridden() {}
}
