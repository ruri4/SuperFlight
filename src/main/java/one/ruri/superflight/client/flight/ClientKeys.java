package one.ruri.superflight.client.flight;

import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class ClientKeys {
    public static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("superflight", "general"));
    private static final Map<KeyMapping, Boolean> WAS_DOWN = new IdentityHashMap<>();

    public static boolean pressed(KeyMapping mapping) {
        boolean hadClick = false;

        while (mapping.consumeClick()) {
            hadClick = true;
        }

        boolean down = mapping.isDown();
        boolean was = Boolean.TRUE.equals(WAS_DOWN.get(mapping));
        if (down) {
            WAS_DOWN.put(mapping, Boolean.TRUE);
        } else {
            WAS_DOWN.remove(mapping);
        }

        return hadClick && down && !was;
    }

    public static void reset() {
        WAS_DOWN.clear();
    }

    private ClientKeys() {}
}
