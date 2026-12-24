package one.ruri.superflight.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteOrder;
import net.fabricmc.loader.api.FabricLoader;
import one.ruri.superflight.ModLog;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;

/** Reflective binding to Sodium's block upload for vertices. A record, so the JIT can inline the handles. */
record BulkVertexAccess(MethodHandle writerOf, MethodHandle push) {
    /** Returns null when vertices have to be written one at a time. */
    static @Nullable BulkVertexAccess bind() {
        if (!FabricLoader.getInstance().isModLoaded("sodium") || ByteOrder.nativeOrder() != ByteOrder.LITTLE_ENDIAN) {
            return null;
        }

        try {
            Class<?> writer = Class.forName("net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter");
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            return new BulkVertexAccess(
                    lookup.findStatic(writer, "sodium$tryOf", MethodType.methodType(writer, VertexConsumer.class))
                            .asType(MethodType.methodType(Object.class, VertexConsumer.class)),
                    lookup.findVirtual(
                                    writer,
                                    "sodium$push",
                                    MethodType.methodType(
                                            void.class, MemoryStack.class, long.class, int.class, VertexFormat.class))
                            .asType(MethodType.methodType(
                                    void.class,
                                    Object.class,
                                    MemoryStack.class,
                                    long.class,
                                    int.class,
                                    VertexFormat.class)));
        } catch (ReflectiveOperationException | LinkageError e) {
            ModLog.forClass(BulkVertexAccess.class)
                    .warn("This Sodium version has no known block upload, the drive unit draws slower", e);
            return null;
        }
    }

    /** Returns null when this consumer only takes single vertices. */
    @Nullable
    Object writerFor(VertexConsumer out) {
        try {
            return (Object) this.writerOf.invokeExact(out);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    void push(Object writer, long vertices, int count, VertexFormat format) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            this.push.invokeExact(writer, stack, vertices, count, format);
        } catch (Throwable error) {
            throw failure(error);
        }
    }

    private static RuntimeException failure(Throwable t) {
        // MethodHandle.invokeExact declares Throwable, so failures are rethrown with their original type or wrapped.
        if (t instanceof Error error) {
            throw error;
        }

        return t instanceof RuntimeException runtime ? runtime : new IllegalStateException(t);
    }
}
