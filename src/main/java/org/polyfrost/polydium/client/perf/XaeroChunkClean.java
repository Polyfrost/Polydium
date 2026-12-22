package org.polyfrost.polydium.client.perf;

import net.minecraft.world.level.chunk.LevelChunk;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/** Reads the public field Xaero's World Map adds to LevelChunk. A constant handle compiles to a plain field read. */
public final class XaeroChunkClean {
    private static final MethodHandle GETTER = find();
    public static final boolean AVAILABLE = GETTER != null;

    private XaeroChunkClean() {
    }

    private static MethodHandle find() {
        try {
            return MethodHandles.publicLookup().unreflectGetter(LevelChunk.class.getDeclaredField("xaero_wm_chunkClean"))
                .asType(MethodType.methodType(boolean.class, Object.class));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static boolean get(Object chunk) {
        try {
            return (boolean) GETTER.invokeExact(chunk);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
