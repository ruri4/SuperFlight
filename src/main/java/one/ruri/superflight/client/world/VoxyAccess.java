package one.ruri.superflight.client.world;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.world.level.Level;

/** Reflective binding to Voxy's stored terrain. A record, so the JIT can inline the handles. */
record VoxyAccess(
        int coarsestLevel,
        MethodHandle engineOf,
        MethodHandle retain,
        MethodHandle release,
        MethodHandle acquire,
        MethodHandle drop,
        MethodHandle data,
        MethodHandle index,
        MethodHandle air) {
    static VoxyAccess bind() throws ReflectiveOperationException {
        Class<?> engine = Class.forName("me.cortex.voxy.common.world.WorldEngine");
        Class<?> section = Class.forName("me.cortex.voxy.common.world.WorldSection");
        Class<?> mapper = Class.forName("me.cortex.voxy.common.world.other.Mapper");
        Class<?> identifier = Class.forName("me.cortex.voxy.commonImpl.WorldIdentifier");
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        MethodType refCount = MethodType.methodType(void.class);
        MethodType onObject = MethodType.methodType(void.class, Object.class);
        return new VoxyAccess(
                engine.getField("MAX_LOD_LAYER").getInt(null),
                lookup.findStatic(identifier, "ofEngineNullable", MethodType.methodType(engine, Level.class))
                        .asType(MethodType.methodType(Object.class, Level.class)),
                lookup.findVirtual(engine, "acquireRef", refCount).asType(onObject),
                lookup.findVirtual(engine, "releaseRef", refCount).asType(onObject),
                lookup.findVirtual(
                                engine,
                                "acquireIfExists",
                                MethodType.methodType(section, int.class, int.class, int.class, int.class))
                        .asType(MethodType.methodType(
                                Object.class, Object.class, int.class, int.class, int.class, int.class)),
                lookup.findVirtual(section, "release", MethodType.methodType(int.class))
                        .asType(onObject),
                lookup.findVirtual(section, "_unsafeGetRawDataArray", MethodType.methodType(long[].class))
                        .asType(MethodType.methodType(long[].class, Object.class)),
                lookup.findStatic(
                        section, "getIndex", MethodType.methodType(int.class, int.class, int.class, int.class)),
                lookup.findStatic(mapper, "isAir", MethodType.methodType(boolean.class, long.class)));
    }

    /** Returns null while Voxy has no terrain open for the level. */
    Object engineFor(Level level) {
        try {
            return (Object) engineOf.invokeExact(level);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    void retainEngine(Object engine) {
        try {
            retain.invokeExact(engine);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    void releaseEngine(Object engine) {
        try {
            release.invokeExact(engine);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    /** Returns null when nothing is stored at that position. */
    Object acquireSection(Object engine, int level, int x, int y, int z) {
        try {
            return (Object) acquire.invokeExact(engine, level, x, y, z);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    void releaseSection(Object section) {
        try {
            drop.invokeExact(section);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    /** The array is only valid while the section is held. */
    long[] voxels(Object section) {
        try {
            return (long[]) data.invokeExact(section);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    boolean isAir(long[] voxels, int x, int y, int z) {
        try {
            int slot = (int) index.invokeExact(x, y, z);
            return (boolean) air.invokeExact(voxels[slot]);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    private static RuntimeException failure(Throwable t) {
        // MethodHandle.invokeExact declares Throwable; Error is rethrown and the rest wrapped.
        if (t instanceof Error error) {
            throw error;
        }

        return t instanceof RuntimeException runtime ? runtime : new IllegalStateException(t);
    }
}
