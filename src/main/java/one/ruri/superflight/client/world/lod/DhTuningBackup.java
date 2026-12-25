package one.ruri.superflight.client.world.lod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Persists, restores, and clears the Distant Horizons settings backup file. */
final class DhTuningBackup {
    private static final Logger LOG = ModLog.forClass(DhTuningBackup.class);
    private static final Path BACKUP_FILE =
            FabricLoader.getInstance().getConfigDir().resolve("superflight-dh-original.txt");

    private DhTuningBackup() {}

    static void writeBackupIfNeeded() {
        try {
            if (Files.exists(BACKUP_FILE)) {
                return;
            }

            Object overdraw =
                    DhTuning.overdrawTouched ? DhTuning.savedOverdraw : DhTuning.entryGet(DhTuning.overdrawEntry);
            Object dither =
                    DhTuning.ditherFadeTouched ? DhTuning.savedDitherFade : DhTuning.entryGet(DhTuning.ditherFadeEntry);
            Object fast = DhTuning.fastMovementTouched
                    ? DhTuning.savedFastMovement
                    : DhTuning.entryGet(DhTuning.fastMovementEntry);
            StringBuilder text = new StringBuilder();
            if (overdraw != null) {
                text.append("overdraw=").append(overdraw).append('\n');
            }

            if (dither != null) {
                text.append("ditherFade=").append(dither).append('\n');
            }

            if (fast != null) {
                text.append("fastMovement=").append(fast).append('\n');
            }

            Files.writeString(BACKUP_FILE, text.toString());
        } catch (IOException error) {
            LOG.debug("could not write the Distant Horizons settings backup: {}", error.toString());
        }
    }

    static void clearBackupIfRestored() {
        try {
            if (DhTuning.overdrawTouched || DhTuning.ditherFadeTouched || DhTuning.fastMovementTouched) {
                return;
            }

            Files.deleteIfExists(BACKUP_FILE);
        } catch (IOException error) {
            LOG.debug("could not delete the Distant Horizons settings backup: {}", error.toString());
        }
    }

    static void recoverFromBackup() {
        try {
            if (!Files.exists(BACKUP_FILE)) {
                return;
            }

            List<String> lines = Files.readAllLines(BACKUP_FILE);
            boolean restored = false;
            List<Object> restoredEntries = new ArrayList<>();

            for (String line : lines) {
                int eq = line.indexOf(61);
                if (eq > 0) {
                    String key = line.substring(0, eq).trim();
                    String value = line.substring(eq + 1).trim();

                    try {
                        switch (key) {
                            case "overdraw":
                                DhTuning.entrySet(DhTuning.overdrawEntry, Float.parseFloat(value));
                                restoredEntries.add(DhTuning.overdrawEntry);
                                restored = true;
                                break;
                            case "ditherFade":
                                DhTuning.entrySet(DhTuning.ditherFadeEntry, Boolean.parseBoolean(value));
                                restoredEntries.add(DhTuning.ditherFadeEntry);
                                restored = true;
                                break;
                            case "fastMovement":
                                DhTuning.entrySet(DhTuning.fastMovementEntry, Boolean.parseBoolean(value));
                                restoredEntries.add(DhTuning.fastMovementEntry);
                                restored = true;
                        }
                    } catch (RuntimeException | LinkageError error) {
                        LOG.debug(
                                "could not restore {} from the Distant Horizons settings backup: {}",
                                key,
                                error.toString());
                    }
                }
            }

            Files.deleteIfExists(BACKUP_FILE);
            if (restored) {
                for (Object entry : restoredEntries) {
                    DhTuning.entrySave(entry);
                }
            }
        } catch (IOException | RuntimeException | LinkageError error) {
            LOG.debug("could not read the Distant Horizons settings backup: {}", error.toString());
        }
    }
}
