package one.ruri.superflight.client.ui;

import java.util.ArrayList;
import java.util.List;
import one.ruri.superflight.FxConfig;
import one.ruri.superflight.client.render.EffectOffsets;

/** Looks up editable effect entries, lock state, and component labels. */
final class EffectEditEntries {
    private EffectEditEntries() {}

    private static EffectOffsets.Entry entry(String id) {
        for (EffectOffsets.Entry entry : EffectOffsets.EFFECTS) {
            if (entry.id().equals(id)) {
                return entry;
            }
        }

        return EffectOffsets.EFFECTS.isEmpty() ? null : EffectOffsets.EFFECTS.get(0);
    }

    static boolean locked(String id) {
        return !"afterburner".equals(id) && !"thruster".equals(id)
                ? false
                : FxConfig.SPEC.isLoaded() && !FxConfig.JETPACK_ENABLED.get();
    }

    static String name(String id) {
        EffectOffsets.Entry entry = entry(id);
        return entry == null ? id : entry.name();
    }

    static List<Integer> components(String id) {
        List<Integer> components = new ArrayList<>(6);
        components.add(0);
        components.add(1);
        components.add(2);
        if (EffectOffsets.scalable(id)) {
            components.add(3);
        }

        if (EffectOffsets.lengthAdjustable(id)) {
            components.add(4);
        }

        if (EffectOffsets.spacingAdjustable(id)) {
            components.add(5);
        }

        return components;
    }

    static String componentLabel(int component) {
        return switch (component) {
            case 0 -> "LEFT / RIGHT";
            case 1 -> "FRONT / BACK";
            case 2 -> "UP / DOWN";
            case 3 -> "SIZE";
            case 4 -> "LENGTH";
            default -> "SPACING";
        };
    }
}
