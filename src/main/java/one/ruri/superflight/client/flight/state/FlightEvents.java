package one.ruri.superflight.client.flight.state;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Listeners are registered once at client start and called in that order. */
public final class FlightEvents {
    private static final List<FlightListener> LISTENERS = new ArrayList<>();

    private FlightEvents() {}

    public static void register(FlightListener listener) {
        LISTENERS.add(listener);
    }

    public static void announce(Consumer<FlightListener> event) {
        LISTENERS.forEach(event);
    }
}
