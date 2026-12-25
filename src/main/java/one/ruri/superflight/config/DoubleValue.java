package one.ruri.superflight.config;

import java.util.List;

/** A decimal setting, clamped to its range. */
public final class DoubleValue extends ConfigValue<Double> {
    private final double min;
    private final double max;

    DoubleValue(String name, double defaultValue, List<String> comments, double min, double max) {
        super(name, defaultValue, comments);
        this.min = min;
        this.max = max;
    }

    public double min() {
        return this.min;
    }

    public double max() {
        return this.max;
    }

    @Override
    protected Double coerce(Double newValue) {
        if (Double.isNaN(newValue) || Double.isInfinite(newValue)) {
            return this.defaultValue;
        }
        return Math.max(this.min, Math.min(this.max, newValue));
    }

    @Override
    void applyLoaded(Object raw) {
        double parsed;
        if (raw instanceof Number number) {
            parsed = number.doubleValue();
        } else if (raw instanceof String text) {
            parsed = Double.parseDouble(ConfigSpec.normaliseNumber(text));
        } else {
            throw new IllegalArgumentException("expected number but got " + raw);
        }
        this.value = this.coerce(parsed);
    }
}
