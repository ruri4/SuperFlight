package one.ruri.superflight.client.ui.tuning;

import java.util.Locale;
import java.util.function.DoubleFunction;

/** How a slider value is shown, and the unit it is typed in. */
// Only the client thread initializes these types.
@SuppressWarnings("ClassInitializationDeadlock")
@FunctionalInterface
interface SliderFormat {
    double BLOCKS_PER_TICK_PER_MACH = 17.15;
    double ZERO = 1.0E-4;

    Unit PLAIN = new Unit("", "", 1.0);
    Unit MACH = new Unit("M", "", 1.0 / BLOCKS_PER_TICK_PER_MACH);
    Unit KMH = new Unit("", "km/h", 72.0);

    SliderFormat SPEED = new Speed(null, KMH);
    SliderFormat SECONDS = new Scaled(
            new Unit("", "s", 1.0 / 20.0),
            ticks -> String.format(Locale.ROOT, ticks >= 200.0 ? "%.0fs" : "%.1fs", ticks / 20.0));
    SliderFormat DEGREES = new Scaled(
            new Unit("", "deg/s", Math.toDegrees(1.0) * 20.0),
            radPerTick -> String.format(Locale.ROOT, "%.0f deg/s", Math.toDegrees(radPerTick) * 20.0));
    SliderFormat PERCENT =
            new Scaled(new Unit("", "%", 100.0), fraction -> String.format(Locale.ROOT, "%.0f%%", fraction * 100.0));
    SliderFormat PERCENT_FINE =
            new Scaled(new Unit("", "%", 100.0), fraction -> String.format(Locale.ROOT, "%.1f%%", fraction * 100.0));

    String show(double value);

    /** Unit used for typing while the slider sits at this value. */
    default Unit unit(double value) {
        return PLAIN;
    }

    /** Unit after a letter was typed, the current one when the letter means nothing here. */
    default Unit unitFor(int letter, int previousLetter, Unit current) {
        return current;
    }

    /** Speed with a word in place of zero, for example OFF. */
    static SliderFormat speedOr(String zeroLabel) {
        return new Speed(zeroLabel, MACH);
    }

    /** Text around the typed number, and how many of this unit make up one config unit. */
    record Unit(String prefix, String suffix, double perConfigUnit) {}

    record Scaled(Unit typedUnit, DoubleFunction<String> text) implements SliderFormat {
        @Override
        public String show(double value) {
            return this.text.apply(value);
        }

        @Override
        public Unit unit(double value) {
            return this.typedUnit;
        }
    }

    record Speed(String zeroLabel, Unit zeroUnit) implements SliderFormat {
        @Override
        public String show(double value) {
            if (this.zeroLabel != null && value <= ZERO) {
                return this.zeroLabel;
            }
            return value >= BLOCKS_PER_TICK_PER_MACH
                    ? String.format(Locale.ROOT, "M%.2f", value / BLOCKS_PER_TICK_PER_MACH)
                    : String.format(Locale.ROOT, "%.0f km/h", value * 72.0);
        }

        @Override
        public Unit unit(double value) {
            if (value <= ZERO) {
                return this.zeroUnit;
            }
            return value >= BLOCKS_PER_TICK_PER_MACH ? MACH : KMH;
        }

        @Override
        public Unit unitFor(int letter, int previousLetter, Unit current) {
            int lower = Character.toLowerCase(letter);
            if (lower == 'k') {
                return KMH;
            }
            // The m in km/h does not mean Mach.
            return lower == 'm' && Character.toLowerCase(previousLetter) != 'k' ? MACH : current;
        }
    }
}
