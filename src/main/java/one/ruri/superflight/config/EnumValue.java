package one.ruri.superflight.config;

import java.util.List;
import java.util.Locale;

/** A setting picked from a fixed list of names. */
public final class EnumValue<E extends Enum<E>> extends ConfigValue<E> {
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
