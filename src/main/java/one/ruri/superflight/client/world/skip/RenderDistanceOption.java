package one.ruri.superflight.client.world.skip;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.LevelRenderer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.config.client.ChunkSkipSettings;
import org.slf4j.Logger;

final class RenderDistanceOption {
    private static final Logger LOG = ModLog.forClass(RenderDistanceOption.class);
    private static final Path RENDER_DISTANCE_FILE =
            FabricLoader.getInstance().getConfigDir().resolve("superflight-flight-render-distance.txt");
    private static final long NANOS_PER_MS = 1_000_000L;

    private static Field optionValueField;
    private static Field lastViewDistanceField;
    private static boolean directRenderDistanceWarned;
    private static boolean recovered;

    private RenderDistanceOption() {}

    static int get(Minecraft mc) {
        return mc.options != null ? mc.options.renderDistance().get() : -1;
    }

    static void set(Minecraft mc, int value, String reason) {
        if (mc.options == null) {
            return;
        }
        int before = mc.options.renderDistance().get();
        if (before == value) {
            return;
        }
        boolean direct = ChunkSkipSettings.TEST_BYPASS_RENDER_DISTANCE_REBUILD.get() && setDirect(mc, value);
        long start = System.nanoTime();
        if (!direct) {
            mc.options.renderDistance().set(value);
        }
        long ms = (System.nanoTime() - start) / NANOS_PER_MS;
        LOG.debug(
                "client render distance {} -> {} ({}) took {} ms{}",
                before,
                value,
                reason,
                ms,
                direct ? " [direct, no allChanged]" : "");
    }

    static void persist(int value) {
        try {
            Files.writeString(RENDER_DISTANCE_FILE, Integer.toString(value));
        } catch (IOException error) {
            LOG.warn("could not write the render distance backup", error);
        }
    }

    static void syncBackup(Minecraft mc, int playerValue) {
        if (mc.options == null) {
            return;
        }
        int flightRd = ChunkSkipSettings.FLIGHT_RENDER_DISTANCE.get();
        int current = playerValue > 0 ? playerValue : get(mc);
        if (current <= flightRd) {
            return;
        }
        try {
            if (Files.exists(RENDER_DISTANCE_FILE)
                    && Integer.parseInt(Files.readString(RENDER_DISTANCE_FILE).trim()) == current) {
                return;
            }
            Files.writeString(RENDER_DISTANCE_FILE, Integer.toString(current));
        } catch (IOException | RuntimeException error) {
            LOG.warn("could not write the render distance backup", error);
        }
    }

    static void recover(Minecraft mc) {
        if (recovered || mc.options == null) {
            return;
        }
        recovered = true;
        try {
            if (!Files.exists(RENDER_DISTANCE_FILE)) {
                return;
            }
            int value = Integer.parseInt(Files.readString(RENDER_DISTANCE_FILE).trim());
            int flightRd = ChunkSkipSettings.FLIGHT_RENDER_DISTANCE.get();
            if (value <= flightRd) {
                Files.deleteIfExists(RENDER_DISTANCE_FILE);
                return;
            }
            if (get(mc) <= flightRd) {
                set(mc, value, "recover after unclean exit");
            }
        } catch (IOException | RuntimeException error) {
            LOG.warn("could not recover the render distance backup", error);
        }
    }

    private static boolean setDirect(Minecraft mc, int value) {
        try {
            if (optionValueField == null) {
                optionValueField = findField(OptionInstance.class, "value");
            }
            if (lastViewDistanceField == null) {
                lastViewDistanceField = findField(LevelRenderer.class, "lastViewDistance");
            }
            optionValueField.set(mc.options.renderDistance(), value);
            lastViewDistanceField.setInt(mc.levelRenderer, mc.options.getEffectiveRenderDistance());
            if (mc.level != null) {
                mc.level.getChunkSource().updateViewRadius(mc.options.getEffectiveRenderDistance());
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            if (!directRenderDistanceWarned) {
                directRenderDistanceWarned = true;
                LOG.warn("direct render distance change unavailable: {}", error.toString());
            }
            return false;
        }
    }

    private static Field findField(Class<?> type, String name) throws NoSuchFieldException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
