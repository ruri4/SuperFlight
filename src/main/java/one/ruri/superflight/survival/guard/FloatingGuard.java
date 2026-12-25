package one.ruri.superflight.survival.guard;

import java.lang.reflect.Field;
import net.minecraft.server.level.ServerPlayer;
import one.ruri.superflight.ModLog;
import one.ruri.superflight.survival.player.MachCoreData;
import org.slf4j.Logger;

public final class FloatingGuard {
    private static final Logger LOG = ModLog.forClass(FloatingGuard.class);
    private static final String[] PLAYER_NAMES = new String[] {"player", "player"};
    private static final String[] FLOATING_NAMES = new String[] {"clientIsFloating", "clientIsFloating"};
    private static final String[] TICK_NAMES = new String[] {"aboveGroundTickCount", "aboveGroundTickCount"};
    private static Class<?> resolvedFor;
    private static Field playerField;
    private static Field floatingField;
    private static Field aboveGroundTickField;
    private static boolean broken;

    public static void resetIfWearingCore(Object listener) {
        if (listener != null && !broken) {
            try {
                if (resolvedFor != listener.getClass()) {
                    resolve(listener.getClass());
                }

                if (playerField == null || floatingField == null || aboveGroundTickField == null) {
                    return;
                }

                if (!(playerField.get(listener) instanceof ServerPlayer serverPlayer
                        && MachCoreData.hasCore(serverPlayer))) {
                    return;
                }

                floatingField.setBoolean(listener, false);
                aboveGroundTickField.setInt(listener, 0);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                LOG.trace("floating guard reset failed: {}", error.toString());
            }
        }
    }

    private static void resolve(Class<?> type) {
        resolvedFor = type;
        playerField = find(type, PLAYER_NAMES);
        floatingField = find(type, FLOATING_NAMES);
        aboveGroundTickField = find(type, TICK_NAMES);
        broken = playerField == null || floatingField == null || aboveGroundTickField == null;
    }

    private static Field find(Class<?> type, String[] names) {
        for (String name : names) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                LOG.trace("floating guard field {} not found on {}: {}", name, type.getName(), error.toString());
            }
        }

        return null;
    }

    private FloatingGuard() {}
}
