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
    private volatile Runnable saveHandler;
    private volatile boolean loaded;

    ConfigSpec() {}

    public boolean isLoaded() {
        return this.loaded;
    }

    public void save() {
        Runnable handler = this.saveHandler;
        if (handler != null) {
            handler.run();
        }
    }

    public List<? extends ConfigValue<?>> getValues() {
        return Collections.unmodifiableList(this.values);
    }

    public ConfigValue<?> getValue(String dottedPath) {
        return this.valuesByPath.get(dottedPath);
    }

    void bindSaveHandler(Runnable handler) {
        this.saveHandler = handler;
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
        if (this.loaded) {
            this.save();
        }
    }

    static String normaliseNumber(String text) {
        String trimmed = text.trim();
        return trimmed.replace("_", "");
    }

    interface Node {}

    static final class SectionNode implements Node {
        final String name;
        final List<String> comments;
        final List<Node> children = new ArrayList<>();

        SectionNode(String name, List<String> comments) {
            this.name = name;
            this.comments = comments;
        }
    }

    public static final class Builder {
        private final ConfigSpec spec = new ConfigSpec();
        private final List<SectionNode> stack = new ArrayList<>();
        private List<String> pendingComments = new ArrayList<>();

        public Builder comment(String... comments) {
            if (comments != null) {
                for (String comment : comments) {
                    if (comment != null) {
                        this.pendingComments.add(comment);
                    }
                }
            }
            return this;
        }

        public Builder push(String name) {
            Objects.requireNonNull(name, "name");
            SectionNode section = new SectionNode(name, this.takeComments());
            this.currentChildren().add(section);
            this.stack.add(section);
            return this;
        }

        public Builder pop() {
            if (this.stack.isEmpty()) {
                throw new IllegalStateException("config section stack underflow (pop without push)");
            }
            this.stack.remove(this.stack.size() - 1);
            return this;
        }

        public BooleanValue define(String key, boolean defaultValue) {
            return this.add(new BooleanValue(this.spec, key, this.pathOf(key), defaultValue, this.takeComments()));
        }

        public ConfigValue<String> define(String key, String defaultValue) {
            String actual = defaultValue == null ? "" : defaultValue;
            return this.add(new ConfigValue<>(this.spec, key, this.pathOf(key), actual, this.takeComments()));
        }

        public IntValue defineInRange(String key, int defaultValue, int min, int max) {
            return this.add(
                    new IntValue(this.spec, key, this.pathOf(key), defaultValue, this.takeComments(), min, max));
        }

        public DoubleValue defineInRange(String key, double defaultValue, double min, double max) {
            return this.add(
                    new DoubleValue(this.spec, key, this.pathOf(key), defaultValue, this.takeComments(), min, max));
        }

        public <E extends Enum<E>> EnumValue<E> defineEnum(String key, E defaultValue) {
            Objects.requireNonNull(defaultValue, "defaultValue");
            return this.add(new EnumValue<>(
                    this.spec,
                    key,
                    this.pathOf(key),
                    defaultValue,
                    this.takeComments(),
                    defaultValue.getDeclaringClass()));
        }

        public ConfigSpec build() {
            if (!this.stack.isEmpty()) {
                throw new IllegalStateException("unbalanced push/pop: " + this.stack.size() + " section(s) still open");
            }
            return this.spec;
        }

        private <V extends ConfigValue<?>> V add(V value) {
            this.currentChildren().add(value);
            this.spec.values.add(value);
            this.spec.valuesByPath.put(value.getPath(), value);
            return value;
        }

        private List<Node> currentChildren() {
            return this.stack.isEmpty() ? this.spec.roots : this.stack.get(this.stack.size() - 1).children;
        }

        private String pathOf(String key) {
            Objects.requireNonNull(key, "key");
            if (this.stack.isEmpty()) {
                return key;
            }
            StringBuilder path = new StringBuilder();
            for (SectionNode section : this.stack) {
                if (!path.isEmpty()) {
                    path.append('.');
                }
                path.append(section.name);
            }
            path.append('.').append(key);
            return path.toString();
        }

        private List<String> takeComments() {
            if (this.pendingComments.isEmpty()) {
                return List.of();
            }
            List<String> comments = List.copyOf(this.pendingComments);
            this.pendingComments = new ArrayList<>();
            return comments;
        }
    }

    public static class ConfigValue<T> implements Node {
        final ConfigSpec spec;
        final String name;
        final String path;
        final T defaultValue;
        final List<String> comments;
        T value;
        private BooleanSupplier lock = () -> false;

        ConfigValue(ConfigSpec spec, String name, String path, T defaultValue, List<String> comments) {
            this.spec = spec;
            this.name = name;
            this.path = path;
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
        BooleanValue(ConfigSpec spec, String name, String path, boolean defaultValue, List<String> comments) {
            super(spec, name, path, defaultValue, comments);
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

        IntValue(ConfigSpec spec, String name, String path, int defaultValue, List<String> comments, int min, int max) {
            super(spec, name, path, defaultValue, comments);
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

        DoubleValue(
                ConfigSpec spec,
                String name,
                String path,
                double defaultValue,
                List<String> comments,
                double min,
                double max) {
            super(spec, name, path, defaultValue, comments);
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

        EnumValue(ConfigSpec spec, String name, String path, E defaultValue, List<String> comments, Class<E> enumType) {
            super(spec, name, path, defaultValue, comments);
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
