package one.ruri.superflight.config;

import java.util.List;

/** A whole number setting, clamped to its range. */
public final class IntValue extends ConfigValue<Integer> {
    private final int min;
    private final int max;

    IntValue(String name, int defaultValue, List<String> comments, int min, int max) {
        super(name, defaultValue, comments);
        this.min = min;
        this.max = max;
    }

    public int min() {
        return this.min;
    }

    public int max() {
        return this.max;
    }

    @Override
    protected Integer coerce(Integer newValue) {
        return Math.max(this.min, Math.min(this.max, newValue));
    }

    @Override
    void applyLoaded(Object raw) {
        int parsed;
        if (raw instanceof Number number) {
            parsed = number.intValue();
        } else if (raw instanceof String text) {
            parsed = Integer.parseInt(ConfigSpec.normaliseNumber(text));
        } else {
            throw new IllegalArgumentException("expected integer but got " + raw);
        }
        this.value = this.coerce(parsed);
    }
}
