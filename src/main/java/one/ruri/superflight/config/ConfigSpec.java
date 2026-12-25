package one.ruri.superflight.config;

import java.util.*;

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
}
