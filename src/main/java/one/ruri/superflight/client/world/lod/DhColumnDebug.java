package one.ruri.superflight.client.world.lod;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import one.ruri.superflight.ModLog;
import org.slf4j.Logger;

/** Formats Distant Horizons column data points for debug logging. */
public final class DhColumnDebug {
    private static final Logger LOG = ModLog.forClass(DhColumnDebug.class);

    private DhColumnDebug() {}

    public static String describeColumn(int x, int z) {
        if (!DhReflection.columnInit()) {
            return "dh-unavailable";
        }

        try {
            Minecraft mc = Minecraft.getInstance();
            Level level = mc.level;
            if (level == null) {
                return "no-level";
            }

            Object levelWrapper = DhCompat.resolveLevelWrapper();
            if (levelWrapper == null) {
                return "no-wrapper";
            }

            Object result = DhReflection.getColumnData.invoke(
                    DhReflection.terrainRepo, levelWrapper, x, z, DhReflection.softCacheForThread());
            if (result != null && DhReflection.resultSuccess.getBoolean(result)) {
                if (!(DhReflection.resultPayload.get(result) instanceof Object[] dataPoints)) {
                    return "no-points";
                } else {
                    StringBuilder b = new StringBuilder();
                    int n = 0;

                    for (Object point : dataPoints) {
                        if (point != null && n < 8) {
                            int top = DhReflection.topYBlockPos.getInt(point);
                            int bottom = DhReflection.bottomYBlockPos.getInt(point);
                            boolean air = false;

                            try {
                                Object wrapper = DhReflection.blockStateWrapperField.get(point);
                                air = wrapper != null
                                        && DhReflection.isAirMethod != null
                                        && Boolean.TRUE.equals(DhReflection.isAirMethod.invoke(wrapper));
                            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                                LOG.trace("block state air probe failed: {}", error.toString());
                            }

                            b.append(n == 0 ? "" : " ")
                                    .append(bottom)
                                    .append("..")
                                    .append(top)
                                    .append(air ? "a" : "s");
                            n++;
                        }
                    }

                    return b.length() == 0 ? "empty" : b.toString();
                }
            } else {
                return "no-data";
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            return "error-" + error.getClass().getSimpleName();
        }
    }
}
