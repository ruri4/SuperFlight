package one.ruri.superflight.client.world;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class YsmCompat {
    private static final Logger LOG = ModLog.forClass(YsmCompat.class);
    private static final Path CLIENT_CONFIG =
            FabricLoader.getInstance().getConfigDir().resolve("yes_steve_model-client.toml");
    private static final long REREAD_MS = 1000L;
    private static long lastCheckMs;
    private static long lastModified = -1L;
    private static boolean selfModelDisabled;
    private static boolean previousDisabled;

    private YsmCompat() {}

    public static boolean selfModelDisabled() {
        long now = System.currentTimeMillis();
        if (now - lastCheckMs < 1000L) {
            return selfModelDisabled;
        }

        lastCheckMs = now;

        try {
            if (!Files.exists(CLIENT_CONFIG)) {
                selfModelDisabled = false;
                lastModified = -1L;
                return false;
            }

            long modified = Files.getLastModifiedTime(CLIENT_CONFIG).toMillis();
            if (modified == lastModified) {
                return selfModelDisabled;
            }

            lastModified = modified;
            boolean disabled =
                    readGeneralBoolean(Files.readAllLines(CLIENT_CONFIG, StandardCharsets.UTF_8), "DisableSelfModel");
            selfModelDisabled = disabled;
            return disabled;
        } catch (IOException | RuntimeException error) {
            LOG.trace("YSM client config read failed: {}", error.toString());
            return selfModelDisabled;
        }
    }

    private static boolean readGeneralBoolean(List<String> lines, String key) {
        boolean inGeneral = false;

        for (String raw : lines) {
            String line = raw.trim();
            if (!line.isEmpty() && !line.startsWith("#")) {
                if (line.startsWith("[")) {
                    inGeneral = line.equals("[general]");
                } else if (inGeneral) {
                    int eq = line.indexOf(61);
                    if (eq >= 0 && line.substring(0, eq).trim().equals(key)) {
                        return Boolean.parseBoolean(line.substring(eq + 1).trim());
                    }
                }
            }
        }

        return false;
    }
}
