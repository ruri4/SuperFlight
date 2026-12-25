package one.ruri.superflight.config;

import java.util.List;

/** An on/off setting. */
public final class BooleanValue extends ConfigValue<Boolean> {
    BooleanValue(String name, boolean defaultValue, List<String> comments) {
        super(name, defaultValue, comments);
    }

    @Override
    void applyLoaded(Object raw) {
        if (raw instanceof Boolean bool) {
            this.value = bool;
            return;
        }
        if (raw instanceof String text) {
            if ("true".equalsIgnoreCase(text)) {
                this.value = Boolean.TRUE;
                return;
            }
            if ("false".equalsIgnoreCase(text)) {
                this.value = Boolean.FALSE;
                return;
            }
        }
        throw new IllegalArgumentException("expected boolean but got " + raw);
    }
}
