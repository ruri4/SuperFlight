package one.ruri.superflight.client.render.effect;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.client.ui.CoreGate;
import one.ruri.superflight.client.ui.effect.EffectWheelScreen;

public final class EffectOffsets {
    public static final List<EffectOffsets.Entry> EFFECTS = List.of(
            new EffectOffsets.Entry("afterburner", "Jetpack flames"),
            new EffectOffsets.Entry("thruster", "Jetpack"),
            new EffectOffsets.Entry("airflow", "Supersonic airflow"),
            new EffectOffsets.Entry("vapour", "Condensation cloud"),
            new EffectOffsets.Entry("contrail", "Contrail"),
            new EffectOffsets.Entry("odmeteor", "OD meteor"),
            new EffectOffsets.Entry("orb", "Charge orbs"));
    static final Map<String, double[]> VALUES = new LinkedHashMap<>();
    static final Map<String, Boolean> VISIBLE = new LinkedHashMap<>();
    private static boolean editing;

    private static String current = "afterburner";

    public static boolean scalable(String id) {
        return !"odmeteor".equals(id);
    }

    public static boolean visible(String id) {
        EffectOffsetStore.ensureLoaded();
        return VISIBLE.getOrDefault(id, Boolean.TRUE);
    }

    public static boolean setVisible(String id, boolean on) {
        EffectOffsetStore.ensureLoaded();
        VISIBLE.put(id, on);
        EffectOffsetStore.save();
        return on;
    }

    public static boolean toggleVisible(String id) {
        return setVisible(id, !visible(id));
    }

    public static boolean lengthAdjustable(String id) {
        return "afterburner".equals(id);
    }

    public static boolean spacingAdjustable(String id) {
        return "afterburner".equals(id);
    }

    public static double spacing(String id) {
        double[] v = values(id);
        return Math.max(0.0, Math.min(2.5, v[5]));
    }

    public static double scale(String id) {
        double[] v = values(id);
        return Math.max(EffectOffsetDefaults.scaleMin(id), Math.min(EffectOffsetDefaults.scaleMax(id), v[3]));
    }

    public static double length(String id) {
        double[] v = values(id);
        return Math.max(EffectOffsetDefaults.lengthMin(id), Math.min(EffectOffsetDefaults.lengthMax(id), v[4]));
    }

    public static void openWheel() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            if (CoreGate.allowPanel()) {
                mc.gui.setScreen(new EffectWheelScreen());
            }
        }
    }

    public static boolean previewHeld() {
        return false;
    }

    public static void select(String id) {
        current = id;
        editing = true;
    }

    public static String currentId() {
        return current;
    }

    public static double component(String id, int index) {
        double[] v = values(id);
        return index >= 0 && index <= 5 ? v[index] : 0.0;
    }

    public static void setComponent(String id, int index, double value) {
        if (index >= 0 && index <= 5) {
            double[] v = values(id);
            v[index] = Math.max(
                    EffectOffsetDefaults.componentMin(id, index),
                    Math.min(EffectOffsetDefaults.componentMax(id, index), value));
            EffectOffsetStore.markDirty();
        }
    }

    public static boolean editing() {
        return editing;
    }

    public static Vec3 raw(String id) {
        double[] v = values(id);
        return new Vec3(v[0], v[1], v[2]);
    }

    public static Vec3 worldOffset(LocalPlayer player, String id) {
        Vec3 local = raw(id);
        if (local.lengthSqr() < 1.0E-8 || player == null) {
            return Vec3.ZERO;
        } else {
            return EffectSpace.active(player)
                    ? EffectSpace.toWorld(EffectSpace.rotation(), local)
                    : EffectAnchor.local(player, local);
        }
    }

    private static double[] values(String id) {
        EffectOffsetStore.ensureLoaded();
        return VALUES.computeIfAbsent(id, EffectOffsetDefaults::fresh);
    }

    public static String displayName(String id) {
        for (EffectOffsets.Entry entry : EFFECTS) {
            if (entry.id().equals(id)) {
                return entry.name();
            }
        }

        return id;
    }

    public static void reset(String id) {
        double[] v = values(id);
        double[] defaults = EffectOffsetDefaults.fresh(id);
        System.arraycopy(defaults, 0, v, 0, defaults.length);
        EffectOffsetStore.save();
        announce(
                Minecraft.getInstance(),
                displayName(id)
                        + (scalable(id) ? ": position, size and length reset to default" : ": position reset to zero"));
    }

    private static void announce(Minecraft mc, String text) {
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal(text));
        }
    }

    private static String f(double value) {
        return String.format(Locale.ROOT, "%+.2f", value);
    }

    public static List<String> lines(String id) {
        double[] v = values(id);
        List<String> out = new ArrayList<>(1);
        out.add("X " + f(v[0]) + "  Y " + f(v[1]) + "  Z " + f(v[2])
                + (scalable(id) ? "  size " + String.format(Locale.ROOT, "%.2f", v[3]) : "")
                + (lengthAdjustable(id) ? "  length " + String.format(Locale.ROOT, "%.2f", v[4]) : "")
                + (spacingAdjustable(id) ? "  spacing " + String.format(Locale.ROOT, "%.2f", v[5]) : ""));
        return out;
    }

    static {
        for (EffectOffsets.Entry entry : EFFECTS) {
            VALUES.put(entry.id(), EffectOffsetDefaults.fresh(entry.id()));
        }
    }

    public record Entry(String id, String name) {}
}
