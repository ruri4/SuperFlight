package one.ruri.superflight.client.world;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

public final class DhTuning {
    private static final Logger LOG = ModLog.forClass(DhTuning.class);
    private static boolean initialised;
    private static boolean available;
    private static Object overdrawEntry;
    private static Object ditherFadeEntry;
    private static Object fastMovementEntry;
    private static Object savedOverdraw;
    private static Object savedDitherFade;
    private static boolean lowered;
    private static final Path BACKUP_FILE =
            FabricLoader.getInstance().getConfigDir().resolve("superflight-dh-original.txt");
    private static boolean fastMovementTouched;
    private static Object savedFastMovement;
    private static boolean overdrawTouched;
    private static float appliedOverdraw = 0.0F / 0.0F;
    private static boolean ditherFadeTouched;
    private static Boolean appliedDitherFade;

    private DhTuning() {}

    public static void setLowOverdraw(boolean low) {
        if (low != lowered && init()) {
            try {
                if (low) {
                    savedOverdraw = entryGet(overdrawEntry);
                    entrySet(overdrawEntry, 0.0F);
                    lowered = true;
                } else {
                    entrySet(overdrawEntry, savedOverdraw);
                    lowered = false;
                }
            } catch (Throwable t) {
                LOG.debug("could not switch the Distant Horizons overdraw setting: {}", t.toString());
            }
        }
    }

    private static Object entryGet(Object entry) {
        if (entry == null) {
            return null;
        }

        try {
            return entry.getClass().getMethod("get").invoke(entry);
        } catch (Throwable t) {
            return null;
        }
    }

    private static void entrySet(Object entry, Object value) {
        if (entry != null && value != null) {
            try {
                try {
                    entry.getClass()
                            .getMethod("setWithoutFiringEvents", Object.class)
                            .invoke(entry, value);
                } catch (NoSuchMethodException olderDh) {
                    entry.getClass().getMethod("set", Object.class).invoke(entry, value);
                }
            } catch (Throwable var4) {
                LOG.debug("could not write the Distant Horizons config entry: {}", var4.toString());
            }
        }
    }

    private static void entrySave(Object entry) {
        if (entry != null) {
            try {
                entry.getClass().getMethod("save").invoke(entry);
            } catch (Throwable var2) {
                LOG.debug("could not save the Distant Horizons config entry: {}", var2.toString());
            }
        }
    }

    private static Object enumConstant(String className, String name) {
        try {
            for (Object constant : Class.forName(className).getEnumConstants()) {
                if (constant.toString().equals(name)) {
                    return constant;
                }
            }
        } catch (Throwable var6) {
            LOG.debug("could not resolve enum constant {} on {}: {}", name, className, var6.toString());
        }

        return null;
    }

    public static void setOverdraw(float percent) {
        if (init()) {
            try {
                if (!overdrawTouched) {
                    savedOverdraw = entryGet(overdrawEntry);
                    overdrawTouched = true;
                    writeBackupIfNeeded();
                }

                if (!Float.isNaN(appliedOverdraw) && Math.abs(appliedOverdraw - percent) < 0.05F) {
                    return;
                }

                entrySet(overdrawEntry, percent);
                appliedOverdraw = percent;
            } catch (Throwable var2) {
                LOG.debug("could not apply the Distant Horizons overdraw value: {}", var2.toString());
            }
        }
    }

    public static void restoreOverdraw() {
        if (init()) {
            if (overdrawTouched) {
                try {
                    entrySet(overdrawEntry, savedOverdraw);
                    overdrawTouched = false;
                    appliedOverdraw = 0.0F / 0.0F;
                    clearBackupIfRestored();
                } catch (Throwable var1) {
                    LOG.debug("could not restore the Distant Horizons overdraw value: {}", var1.toString());
                }
            }
        }
    }

    public static void setDitherFade(boolean enabled) {
        if (init() && ditherFadeEntry != null) {
            if (appliedDitherFade == null || appliedDitherFade != enabled) {
                try {
                    if (!ditherFadeTouched) {
                        savedDitherFade = entryGet(ditherFadeEntry);
                        ditherFadeTouched = true;
                        writeBackupIfNeeded();
                    }

                    entrySet(ditherFadeEntry, enabled);
                    appliedDitherFade = enabled;
                } catch (Throwable var2) {
                    LOG.debug("could not set the Distant Horizons dither fade flag: {}", var2.toString());
                }
            }
        }
    }

    public static void restoreDitherFade() {
        if (init() && ditherFadeTouched) {
            try {
                if (savedDitherFade != null) {
                    entrySet(ditherFadeEntry, savedDitherFade);
                }
            } catch (Throwable var1) {
                LOG.debug("could not restore the Distant Horizons dither fade flag: {}", var1.toString());
            }

            ditherFadeTouched = false;
            appliedDitherFade = null;
            clearBackupIfRestored();
        }
    }

    private static void writeBackupIfNeeded() {
        try {
            if (Files.exists(BACKUP_FILE)) {
                return;
            }

            Object overdraw = overdrawTouched ? savedOverdraw : entryGet(overdrawEntry);
            Object dither = ditherFadeTouched ? savedDitherFade : entryGet(ditherFadeEntry);
            Object fast = fastMovementTouched ? savedFastMovement : entryGet(fastMovementEntry);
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
        } catch (Throwable var4) {
            LOG.debug("could not write the Distant Horizons settings backup: {}", var4.toString());
        }
    }

    private static void clearBackupIfRestored() {
        try {
            if (overdrawTouched || ditherFadeTouched || fastMovementTouched) {
                return;
            }

            Files.deleteIfExists(BACKUP_FILE);
        } catch (Throwable var1) {
            LOG.debug("could not delete the Distant Horizons settings backup: {}", var1.toString());
        }
    }

    private static void recoverFromBackup() {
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
                                entrySet(overdrawEntry, Float.parseFloat(value));
                                restoredEntries.add(overdrawEntry);
                                restored = true;
                                break;
                            case "ditherFade":
                                entrySet(ditherFadeEntry, Boolean.parseBoolean(value));
                                restoredEntries.add(ditherFadeEntry);
                                restored = true;
                                break;
                            case "fastMovement":
                                entrySet(fastMovementEntry, Boolean.parseBoolean(value));
                                restoredEntries.add(fastMovementEntry);
                                restored = true;
                        }
                    } catch (Throwable var10) {
                        LOG.debug(
                                "could not restore {} from the Distant Horizons settings backup: {}",
                                key,
                                var10.toString());
                    }
                }
            }

            Files.deleteIfExists(BACKUP_FILE);
            if (restored) {
                for (Object entry : restoredEntries) {
                    entrySave(entry);
                }
            }
        } catch (Throwable var11) {
            LOG.debug("could not read the Distant Horizons settings backup: {}", var11.toString());
        }
    }

    public static void restoreAll() {
        if (init()) {
            restoreOverdraw();
            restoreDitherFade();
            restoreFastMovement();
            clearBackupIfRestored();
        }
    }

    private static void restoreFastMovement() {
        if (fastMovementTouched) {
            try {
                if (savedFastMovement != null) {
                    entrySet(fastMovementEntry, savedFastMovement);
                }
            } catch (Throwable var1) {
                LOG.debug("could not restore the Distant Horizons fast movement flag: {}", var1.toString());
            }

            fastMovementTouched = false;
            savedFastMovement = null;
        }
    }

    private static void sanitizeStoredOverdraw() {
        try {
            if (entryGet(overdrawEntry) instanceof Float value && value > 1.0F) {
                entrySet(overdrawEntry, -1.0F);
            }
        } catch (Throwable var2) {
            LOG.debug("could not sanitize the stored Distant Horizons overdraw value: {}", var2.toString());
        }
    }

    private static synchronized boolean init() {
        if (initialised) {
            return available;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.level != null) {
            initialised = true;

            try {
                if (!FabricLoader.getInstance().isModLoaded("distanthorizons")) {
                    return false;
                }

                Class<?> culling =
                        Class.forName("com.seibel.distanthorizons.core.config.Config$Client$Advanced$Graphics$Culling");
                overdrawEntry = culling.getField("overdrawPrevention").get(null);

                Class<?> quality =
                        Class.forName("com.seibel.distanthorizons.core.config.Config$Client$Advanced$Graphics$Quality");

                try {
                    ditherFadeEntry = quality.getField("ditherDhFade").get(null);
                } catch (Throwable ignored) {
                    ditherFadeEntry = null;
                }

                if (overdrawEntry == null) {
                    return false;
                }

                sanitizeStoredOverdraw();
                available = true;

                try {
                    fastMovementEntry =
                            culling.getField("reduceOverdrawWithFastMovement").get(null);
                    if (!fastMovementTouched) {
                        savedFastMovement = entryGet(fastMovementEntry);
                        fastMovementTouched = true;
                        writeBackupIfNeeded();
                    }

                    entrySet(fastMovementEntry, Boolean.TRUE);
                } catch (Throwable var4) {
                    LOG.debug("could not enable the Distant Horizons fast movement flag: {}", var4.toString());
                }

                recoverFromBackup();
            } catch (Throwable t) {
                available = false;
            }

            return available;
        } else {
            return false;
        }
    }
}
