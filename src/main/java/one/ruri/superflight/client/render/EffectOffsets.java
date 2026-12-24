package one.ruri.superflight.client.render;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.client.flight.CoreGate;
import one.ruri.superflight.client.ui.EffectWheelScreen;
import org.slf4j.Logger;

public final class EffectOffsets {
    private static final Logger LOG = ModLog.forClass(EffectOffsets.class);
    public static final List<EffectOffsets.Entry> EFFECTS = List.of(
            new EffectOffsets.Entry("afterburner", "Jetpack flames"),
            new EffectOffsets.Entry("thruster", "Jetpack"),
            new EffectOffsets.Entry("airflow", "Supersonic airflow"),
            new EffectOffsets.Entry("vapour", "Condensation cloud"),
            new EffectOffsets.Entry("contrail", "Contrail"),
            new EffectOffsets.Entry("odmeteor", "OD meteor"),
            new EffectOffsets.Entry("orb", "Charge orbs"));
    private static final Map<String, double[]> VALUES = new LinkedHashMap<>();
    private static final Map<String, Boolean> VISIBLE = new LinkedHashMap<>();
    private static final double STEP = 0.02;
    private static final double FINE = 0.005;
    private static final double SCALE_STEP = 0.05;
    private static final double SCALE_FINE = 0.01;
    private static final double SCALE_MIN = 0.06;
    private static final double SCALE_MAX = 2.5;
    private static final double METEOR_SCALE_MIN = 0.05;
    private static final double METEOR_SCALE_MAX = 6.0;
    private static final double METEOR_SCALE_STEP = 0.1;
    private static final double METEOR_SCALE_FINE = 0.02;
    private static final double LENGTH_STEP = 0.05;
    private static final double LENGTH_FINE = 0.01;
    private static final double LENGTH_MIN = 0.25;
    private static final double LENGTH_MAX = 3.0;
    private static final double THRUSTER_DEFAULT_SCALE = 0.85;
    private static final double AFTERBURNER_DEFAULT_SCALE = 0.292;
    private static final double METEOR_DEFAULT_SCALE = 0.402;
    private static final double SPACING_STEP = 0.02;
    private static final double SPACING_FINE = 0.005;
    private static final double SPACING_MIN = 0.0;
    private static final double SPACING_MAX = 2.5;
    private static final double[] JETPACK_SHELL = new double[] {-0.011, 0.888, 0.109};
    private static final double[] JETPACK_PLUME = new double[] {-0.011, 0.648, 0.348};
    private static final double JETPACK_SPACING = 0.949;
    private static final double[] AIRFLOW_DEFAULT = new double[] {0.0, 0.949, -0.197};
    private static final double[] VAPOUR_DEFAULT = new double[] {0.0, 0.0, -0.607};
    private static final double[] ORB_DEFAULT = new double[] {0.0, -0.112, -0.026};
    private static Path file;
    private static boolean loaded;
    private static boolean editing;
    private static long previewUntil;
    private static String current = "afterburner";
    private static boolean dirty;
    private static final long PREVIEW_MS = 15000L;
    public static final double COMPONENT_MIN = -8.0;
    public static final double COMPONENT_MAX = 8.0;
    private static final String LAYOUT_MARKER = "# layout 2: x lateral, y towards the head, z out of the back";

    private static boolean meteor(String id) {
        return "odmeteor".equals(id);
    }

    private static double scaleMin(String id) {
        return meteor(id) ? 0.05 : 0.06;
    }

    private static double scaleMax(String id) {
        return meteor(id) ? 6.0 : 2.5;
    }

    private static double[] fresh(String id) {
        double[] v = new double[] {0.0, 0.0, 0.0, defaultScale(id), 1.0, defaultSpacing(id)};
        if ("thruster".equals(id)) {
            v[0] = JETPACK_SHELL[0];
            v[1] = JETPACK_SHELL[1];
            v[2] = JETPACK_SHELL[2];
        } else if ("afterburner".equals(id)) {
            v[0] = JETPACK_PLUME[0];
            v[1] = JETPACK_PLUME[1];
            v[2] = JETPACK_PLUME[2];
        } else if ("airflow".equals(id)) {
            v[0] = AIRFLOW_DEFAULT[0];
            v[1] = AIRFLOW_DEFAULT[1];
            v[2] = AIRFLOW_DEFAULT[2];
        } else if ("vapour".equals(id)) {
            v[0] = VAPOUR_DEFAULT[0];
            v[1] = VAPOUR_DEFAULT[1];
            v[2] = VAPOUR_DEFAULT[2];
        } else if ("orb".equals(id)) {
            v[0] = ORB_DEFAULT[0];
            v[1] = ORB_DEFAULT[1];
            v[2] = ORB_DEFAULT[2];
        }

        return v;
    }

    private static double defaultScale(String id) {
        return switch (id) {
            case "thruster" -> 0.85;
            case "afterburner" -> 0.292;
            case "odmeteor" -> 0.402;
            default -> 1.0;
        };
    }

    private static double defaultSpacing(String id) {
        return "afterburner".equals(id) ? 0.949 : 0.0;
    }

    public static boolean scalable(String id) {
        return !"odmeteor".equals(id);
    }

    public static boolean visible(String id) {
        ensureLoaded();
        return VISIBLE.getOrDefault(id, Boolean.TRUE);
    }

    public static boolean setVisible(String id, boolean on) {
        ensureLoaded();
        VISIBLE.put(id, on);
        save();
        return on;
    }

    public static boolean toggleVisible(String id) {
        return setVisible(id, !visible(id));
    }

    public static boolean lengthAdjustable(String id) {
        return "afterburner".equals(id);
    }

    private static double lengthMin(String id) {
        return meteor(id) ? 0.05 : 0.25;
    }

    private static double lengthMax(String id) {
        return meteor(id) ? 8.0 : 3.0;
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
        return Math.max(scaleMin(id), Math.min(scaleMax(id), v[3]));
    }

    public static double length(String id) {
        double[] v = values(id);
        return Math.max(lengthMin(id), Math.min(lengthMax(id), v[4]));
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

    public static double componentMin(String id, int index) {
        return switch (index) {
            case 3 -> scaleMin(id);
            case 4 -> lengthMin(id);
            case 5 -> 0.0;
            default -> -8.0;
        };
    }

    public static double componentMax(String id, int index) {
        return switch (index) {
            case 3 -> scaleMax(id);
            case 4 -> lengthMax(id);
            case 5 -> 2.5;
            default -> 8.0;
        };
    }

    public static double componentDefault(String id, int index) {
        double[] d = fresh(id);
        return index >= 0 && index <= 5 ? d[index] : 0.0;
    }

    public static void setComponent(String id, int index, double value) {
        if (index >= 0 && index <= 5) {
            double[] v = values(id);
            v[index] = Math.max(componentMin(id, index), Math.min(componentMax(id, index), value));
            dirty = true;
        }
    }

    public static void flush() {
        if (dirty) {
            dirty = false;
            save();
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
        ensureLoaded();
        return VALUES.computeIfAbsent(id, EffectOffsets::fresh);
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
        double[] defaults = fresh(id);
        System.arraycopy(defaults, 0, v, 0, defaults.length);
        save();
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

    private static void ensureLoaded() {
        if (!loaded) {
            loaded = true;

            try {
                file = FabricLoader.getInstance().getConfigDir().resolve("superflight-effect-offsets.txt");
                if (Files.exists(file)) {
                    boolean layout2 = false;

                    for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                        if (line.startsWith("#")) {
                            layout2 = layout2 || line.contains("layout 2");
                        } else {
                            int eq = line.indexOf(61);
                            if (eq > 0) {
                                String id = line.substring(0, eq).trim();
                                String[] parts = line.substring(eq + 1).split(",");
                                if (parts.length >= 3 && parts.length <= 7) {
                                    double[] v = VALUES.computeIfAbsent(id, EffectOffsets::fresh);
                                    v[0] = Double.parseDouble(parts[0].trim());
                                    v[1] = Double.parseDouble(parts[1].trim());
                                    v[2] = Double.parseDouble(parts[2].trim());
                                    if (parts.length >= 4) {
                                        v[3] = Double.parseDouble(parts[3].trim());
                                    }

                                    if (parts.length >= 5) {
                                        v[4] = Double.parseDouble(parts[4].trim());
                                    }

                                    if (parts.length >= 6) {
                                        v[5] = Double.parseDouble(parts[5].trim());
                                    }

                                    if (parts.length >= 7) {
                                        VISIBLE.put(id, !"0".equals(parts[6].trim()));
                                    }

                                    if (parts.length < 6) {
                                        double[] fresh = fresh(id);
                                        v[0] = fresh[0];
                                        v[1] = fresh[1];
                                        v[2] = fresh[2];
                                        v[5] = fresh[5];
                                    }
                                }
                            }
                        }
                    }

                    if (!layout2) {
                        for (String id : new String[] {"thruster", "afterburner"}) {
                            double[] v = VALUES.computeIfAbsent(id, EffectOffsets::fresh);
                            double[] defaults = fresh(id);
                            v[0] = defaults[0];
                            v[1] = defaults[1];
                            v[2] = defaults[2];
                        }

                        save();
                    }
                } else {
                    migrateOldEditorFile();
                }
            } catch (IOException | RuntimeException error) {
                LOG.warn("could not read effect offset file", error);
            }
        }
    }

    private static void migrateOldEditorFile() {
        try {
            Path old = FabricLoader.getInstance().getConfigDir().resolve("superflight-afterburner-offset.txt");
            if (!Files.exists(old)) {
                return;
            }

            double[] v = VALUES.get("afterburner");

            for (String line : Files.readAllLines(old, StandardCharsets.UTF_8)) {
                int eq = line.indexOf(61);
                if (eq > 0) {
                    double value = Double.parseDouble(line.substring(eq + 1).trim());
                    switch (line.substring(0, eq).trim()) {
                        case "x":
                            v[0] = value;
                            break;
                        case "y":
                            v[1] = value;
                            break;
                        case "z":
                            v[2] = value;
                    }
                }
            }

            save();
        } catch (IOException | RuntimeException error) {
            LOG.debug("could not migrate the old effect offset file: {}", error.toString());
        }
    }

    public static void save() {
        ensureLoaded();
        if (file != null) {
            try {
                Files.createDirectories(file.getParent());
                StringBuilder text =
                        new StringBuilder("# layout 2: x lateral, y towards the head, z out of the back").append('\n');

                for (EffectOffsets.Entry entry : EFFECTS) {
                    double[] v = VALUES.get(entry.id());
                    text.append(entry.id())
                            .append('=')
                            .append(String.format(Locale.ROOT, "%.3f", v[0]))
                            .append(',')
                            .append(String.format(Locale.ROOT, "%.3f", v[1]))
                            .append(',')
                            .append(String.format(Locale.ROOT, "%.3f", v[2]))
                            .append(',')
                            .append(String.format(Locale.ROOT, "%.3f", v[3]))
                            .append(',')
                            .append(String.format(Locale.ROOT, "%.3f", v[4]))
                            .append(',')
                            .append(String.format(Locale.ROOT, "%.3f", v[5]))
                            .append(VISIBLE.getOrDefault(entry.id(), Boolean.TRUE) ? ",1" : ",0")
                            .append('\n');
                }

                Files.writeString(file, text.toString(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                LOG.warn("could not write effect offset file", e);
            }
        }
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
            VALUES.put(entry.id(), fresh(entry.id()));
        }
    }

    public record Entry(String id, String name) {}
}
