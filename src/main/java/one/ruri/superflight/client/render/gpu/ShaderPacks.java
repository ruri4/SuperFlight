package one.ruri.superflight.client.render.gpu;

import java.lang.reflect.Method;

/** Detects whether an optional Iris shader pack is currently active. */
public final class ShaderPacks {
    private static boolean irisLookedUp;
    private static Method irisShaderPackInUse;
    private static Object irisApiInstance;

    private ShaderPacks() {}

    public static boolean isShaderPackActive() {
        return irisShaderPackInUse();
    }

    private static boolean irisShaderPackInUse() {
        if (!irisLookedUp) {
            irisLookedUp = true;

            try {
                Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object api = apiClass.getMethod("getInstance").invoke(null);
                Method method = apiClass.getMethod("isShaderPackInUse");
                irisApiInstance = api;
                irisShaderPackInUse = method;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // Iris is optional, so a missing or incompatible API leaves shader detection off.
                irisApiInstance = null;
                irisShaderPackInUse = null;
            }
        }

        if (irisApiInstance != null && irisShaderPackInUse != null) {
            try {
                return Boolean.TRUE.equals(irisShaderPackInUse.invoke(irisApiInstance));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                // Iris is optional, so invocation failures leave shader detection off.
                return false;
            }
        } else {
            return false;
        }
    }
}
