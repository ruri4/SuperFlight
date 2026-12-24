package one.ruri.superflight.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

public final class ConfigSpec {
    private final List<Node> roots = new ArrayList<>();
    private final List<ConfigValue<?>> values = new ArrayList<>();
    private final Map<String, ConfigValue<?>> valuesByPath = new LinkedHashMap<>();
    private volatile Runnable changeHandler;
    private volatile boolean loaded;

    private ConfigSpec() {}

    public static Section section(String name, String... comments) {
        return new Section(Objects.requireNonNull(name, "name"), List.of(comments));
    }

    /** Builds a spec from top-level sections, in the order they are written to the file. */
    public static ConfigSpec of(Section... sections) {
        ConfigSpec spec = new ConfigSpec();
        for (Section section : sections) {
            spec.roots.add(section);
            spec.attach(section, section.name + ".");
        }
        return spec;
    }

    private void attach(Section section, String prefix) {
        for (Node node : section.children) {
            if (node instanceof Section nested) {
                this.attach(nested, prefix + nested.name + ".");
            } else if (node instanceof ConfigValue<?> value) {
                value.spec = this;
                value.path = prefix + value.name;
                this.values.add(value);
                this.valuesByPath.put(value.path, value);
            }
        }
    }

    public List<? extends ConfigValue<?>> getValues() {
        return Collections.unmodifiableList(this.values);
    }

    public ConfigValue<?> getValue(String dottedPath) {
        return this.valuesByPath.get(dottedPath);
    }

    void onChange(Runnable handler) {
        this.changeHandler = handler;
    }

    List<Node> roots() {
        return this.roots;
    }

    List<ConfigValue<?>> valueList() {
        return this.values;
    }

    void markLoaded() {
        this.loaded = true;
    }

    void onValueChanged() {
        if (this.loaded && this.changeHandler != null) {
            this.changeHandler.run();
        }
    }

    static String normaliseNumber(String text) {
        String trimmed = text.trim();
        return trimmed.replace("_", "");
    }

    interface Node {}

    /** A named block of settings in the config file. Settings keep the order they are defined in. */
    public static final class Section implements Node {
        final String name;
        final List<String> comments;
        final List<Node> children = new ArrayList<>();
        private List<String> pendingComments = new ArrayList<>();

        private Section(String name, List<String> comments) {
            this.name = name;
            this.comments = comments;
        }

        /** Adds a comment to the next setting defined in this section. */
        public Section comment(String comment) {
            this.pendingComments.add(Objects.requireNonNull(comment, "comment"));
            return this;
        }

        public BooleanValue define(String key, boolean defaultValue) {
            return this.add(new BooleanValue(key, defaultValue, this.takeComments()));
        }

        public ConfigValue<String> define(String key, String defaultValue) {
            Objects.requireNonNull(defaultValue, "defaultValue");
            return this.add(new ConfigValue<>(key, defaultValue, this.takeComments()));
        }

        public IntValue defineInRange(String key, int defaultValue, int min, int max) {
            return this.add(new IntValue(key, defaultValue, this.takeComments(), min, max));
        }

        public DoubleValue defineInRange(String key, double defaultValue, double min, double max) {
            return this.add(new DoubleValue(key, defaultValue, this.takeComments(), min, max));
        }

        public <E extends Enum<E>> EnumValue<E> defineEnum(String key, E defaultValue) {
            Objects.requireNonNull(defaultValue, "defaultValue");
            return this.add(new EnumValue<>(key, defaultValue, this.takeComments(), defaultValue.getDeclaringClass()));
        }

        /** Places sections inside this one, after its own settings. */
        public Section with(Section... nested) {
            this.children.addAll(List.of(nested));
            return this;
        }

        private <V extends ConfigValue<?>> V add(V value) {
            this.children.add(value);
            return value;
        }

        private List<String> takeComments() {
            List<String> comments = List.copyOf(this.pendingComments);
            this.pendingComments = new ArrayList<>();
            return comments;
        }
    }

    public static class ConfigValue<T> implements Node {
        final String name;
        final T defaultValue;
        final List<String> comments;
        T value;
        private ConfigSpec spec;
        private String path;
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

    public static final class BooleanValue extends ConfigValue<Boolean> {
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

    public static final class IntValue extends ConfigValue<Integer> {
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
                parsed = Integer.parseInt(normaliseNumber(text));
            } else {
                throw new IllegalArgumentException("expected integer but got " + raw);
            }
            this.value = this.coerce(parsed);
        }
    }

    public static final class DoubleValue extends ConfigValue<Double> {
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
                parsed = Double.parseDouble(normaliseNumber(text));
            } else {
                throw new IllegalArgumentException("expected number but got " + raw);
            }
            this.value = this.coerce(parsed);
        }
    }

    public static final class EnumValue<E extends Enum<E>> extends ConfigValue<E> {
        private final Class<E> enumType;

        EnumValue(String name, E defaultValue, List<String> comments, Class<E> enumType) {
            super(name, defaultValue, comments);
            this.enumType = enumType;
        }

        public Class<E> enumType() {
            return this.enumType;
        }

        @Override
        void applyLoaded(Object raw) {
            if (this.enumType.isInstance(raw)) {
                this.value = this.enumType.cast(raw);
                return;
            }
            if (raw instanceof String text) {
                String trimmed = text.trim();
                for (E constant : this.enumType.getEnumConstants()) {
                    if (constant.name().equalsIgnoreCase(trimmed)) {
                        this.value = constant;
                        return;
                    }
                }
                throw new IllegalArgumentException(
                        "invalid enum value '" + text + "' for " + this.enumType.getSimpleName());
            }
            throw new IllegalArgumentException(
                    "expected enum string for " + this.enumType.getSimpleName() + " but got " + raw);
        }

        public String allowedValuesText() {
            E[] constants = this.enumType.getEnumConstants();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < constants.length; i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(constants[i].name().toUpperCase(Locale.ROOT));
            }
            return sb.toString();
        }
    }
}
