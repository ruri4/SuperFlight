package one.ruri.superflight.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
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

    private ConfigStore() {}

    public static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("superflight").resolve("config.yml");
    }

    public static synchronized void register(String section, ConfigSpec spec) {
        SECTIONS.put(section, spec);
        spec.bindSaveHandler(ConfigStore::save);
    }

    public static synchronized void loadAll() {
        Path file = configFile();
        Map<String, Object> loadedValues = Map.of();
        boolean needsWrite = !Files.exists(file);

        if (!needsWrite) {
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
            save();
        }
    }

    public static synchronized boolean save() {
        if (!loaded || saving) {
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
            return true;
        } catch (IOException e) {
            LOG.warn("Failed to save config file {}: {}", configFile(), e.toString());
            return false;
        } finally {
            saving = false;
        }
    }
}
