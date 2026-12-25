package one.ruri.superflight.client.render.effect;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class EffectOffsetStore {
    private static final Logger LOG = ModLog.forClass(EffectOffsetStore.class);
    private static Path file;
    private static boolean loaded;
    private static boolean dirty;

    private EffectOffsetStore() {}

    static void markDirty() {
        dirty = true;
    }

    public static void flush() {
        if (dirty) {
            dirty = false;
            save();
        }
    }

    static void ensureLoaded() {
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
                                String[] parts = line.substring(eq + 1).split(",", 0);
                                if (parts.length >= 3 && parts.length <= 7) {
                                    double[] v = EffectOffsets.VALUES.computeIfAbsent(id, EffectOffsetDefaults::fresh);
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
                                        EffectOffsets.VISIBLE.put(id, !"0".equals(parts[6].trim()));
                                    }

                                    if (parts.length < 6) {
                                        double[] fresh = EffectOffsetDefaults.fresh(id);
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
                            double[] v = EffectOffsets.VALUES.computeIfAbsent(id, EffectOffsetDefaults::fresh);
                            double[] defaults = EffectOffsetDefaults.fresh(id);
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

            double[] v = EffectOffsets.VALUES.get("afterburner");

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

                for (EffectOffsets.Entry entry : EffectOffsets.EFFECTS) {
                    double[] v = EffectOffsets.VALUES.get(entry.id());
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
                            .append(EffectOffsets.VISIBLE.getOrDefault(entry.id(), Boolean.TRUE) ? ",1" : ",0")
                            .append('\n');
                }

                Files.writeString(file, text.toString(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                LOG.warn("could not write effect offset file", e);
            }
        }
    }
}
