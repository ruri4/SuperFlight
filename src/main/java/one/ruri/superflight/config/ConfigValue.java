package one.ruri.superflight.config;

import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/** One setting in the config file, with its default, comments and current value. */
public class ConfigValue<T> implements ConfigSpec.Node {
    final String name;
    final T defaultValue;
    final List<String> comments;
    T value;
    ConfigSpec spec;
    String path;
    private BooleanSupplier lock = () -> false;

    ConfigValue(String name, T defaultValue, List<String> comments) {
        this.name = name;
        this.defaultValue = defaultValue;
        this.comments = comments;
        this.value = defaultValue;
    }

    /** The value in effect: the default while locked, otherwise the player's own setting. */
    public T get() {
        return this.lock.getAsBoolean() ? this.defaultValue : this.value;
    }

    /** The player's own setting, even while locked. Saving uses this so a lock never overwrites it. */
    T stored() {
        return this.value;
    }

    public void lockWhen(BooleanSupplier condition) {
        this.lock = Objects.requireNonNull(condition, "condition");
    }

    public T getDefault() {
        return this.defaultValue;
    }

    public void set(T newValue) {
        Objects.requireNonNull(newValue, "value");
        this.value = this.coerce(newValue);
        this.spec.onValueChanged();
    }

    public String getKey() {
        return this.name;
    }

    public String getPath() {
        return this.path;
    }

    public List<String> getComments() {
        return this.comments;
    }

    protected T coerce(T newValue) {
        return newValue;
    }

    @SuppressWarnings("unchecked")
    void applyLoaded(Object raw) {
        if (raw == null) {
            return;
        }
        if (this.defaultValue instanceof String) {
            this.value = (T) String.valueOf(raw);
            return;
        }
        if (this.defaultValue != null && !this.defaultValue.getClass().isInstance(raw)) {
            throw new IllegalArgumentException(
                    "expected " + this.defaultValue.getClass().getSimpleName() + " but got "
                            + raw.getClass().getSimpleName());
        }
        this.value = this.coerce((T) raw);
    }
}
