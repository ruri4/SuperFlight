package one.ruri.superflight.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class ConfigStore {
    private static final Logger LOG = ModLog.forScope("Config");
    private static final Map<String, ConfigSpec> SECTIONS = new LinkedHashMap<>();
    private static volatile boolean loaded;
    private static boolean saving;
    private static boolean unsaved;
    private static boolean held;
    private static boolean readOnly;

    private ConfigStore() {}

    public static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("superflight").resolve("config.yml");
    }

    private static Path backupFile() {
        return configFile().resolveSibling("config.backup.yml");
    }

    public static synchronized void register(String section, ConfigSpec spec) {
        SECTIONS.put(section, spec);
        spec.onChange(ConfigStore::valueChanged);
    }

    public static synchronized void loadAll() {
        Path file = configFile();
        Map<String, Object> loadedValues = Map.of();
        boolean exists = Files.exists(file);
        boolean needsWrite = !exists;

        if (exists) {
            try {
                loadedValues = YamlIO.read(file);
            } catch (IOException e) {
                LOG.warn("Failed to read {}, falling back to defaults: {}", file, e.toString());
                needsWrite = true;
            }
        }

        for (Map.Entry<String, ConfigSpec> entry : SECTIONS.entrySet()) {
            String prefix = entry.getKey() + ".";
            ConfigSpec spec = entry.getValue();
            for (ConfigSpec.ConfigValue<?> value : spec.valueList()) {
                String fullPath = prefix + value.getPath();
                if (!loadedValues.containsKey(fullPath)) {
                    needsWrite = true;
                    continue;
                }
                Object raw = loadedValues.get(fullPath);
                try {
                    value.applyLoaded(raw);
                } catch (RuntimeException error) {
                    LOG.warn("Invalid config value at {} ({}), keeping default: {}", fullPath, raw, error.getMessage());
                    needsWrite = true;
                }
            }
            spec.markLoaded();
        }

        loaded = true;
        if (needsWrite) {
            readOnly = exists && !backUp(file);
            unsaved = true;
            save();
        }
    }

    /** Copies the player's file before start-up rewrites it, since entries that failed to load are replaced. */
    private static boolean backUp(Path file) {
        Path backup = backupFile();
        try {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            LOG.info("The config file is being updated, the previous one was copied to {}", backup);
            return true;
        } catch (IOException e) {
            LOG.warn(
                    "Could not copy {} to {}, so settings will not be saved until the next start: {}",
                    file,
                    backup,
                    e.toString());
            return false;
        }
    }

    /** Changes a setting. Returns false when the change failed. */
    public static <T> boolean set(ConfigSpec.ConfigValue<T> value, T newValue) {
        try {
            value.set(newValue);
            return true;
        } catch (RuntimeException error) {
            LOG.warn("config value not persisted (the second game client may hold the file): {}", error.toString());
            return false;
        }
    }

    private static synchronized void valueChanged() {
        unsaved = true;
        save();
    }

    /** Collects changes without writing the file until {@link #resumeSaves}. */
    public static synchronized void holdSaves() {
        held = true;
    }

    public static synchronized void resumeSaves() {
        held = false;
        save();
    }

    /** Writes pending changes. Returns false when they could not be written. */
    public static synchronized boolean save() {
        if (readOnly) {
            return false;
        }
        if (!loaded || saving || held || !unsaved) {
            return true;
        }
        saving = true;
        try {
            Path file = configFile();
            Path parent = file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String yaml = YamlIO.write(SECTIONS);
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(
                    tmp,
                    yaml,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            unsaved = false;
            return true;
        } catch (IOException e) {
            LOG.warn("Failed to save config file {}: {}", configFile(), e.toString());
            return false;
        } finally {
            saving = false;
        }
    }
}
