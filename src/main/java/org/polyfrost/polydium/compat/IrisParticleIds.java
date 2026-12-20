package org.polyfrost.polydium.compat;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;

public final class IrisParticleIds {
    private static final boolean IRIS = Mods.loaded("iris");
    private static volatile boolean resolved;
    private static VarHandle ids;

    private IrisParticleIds() {
    }

    public static void copy(Object from, Object into, int at, int count) {
        if (!IRIS)
            return;
        VarHandle handle = handle(from.getClass());
        if (handle == null)
            return;
        System.arraycopy((int[]) handle.get(from), 0, (int[]) handle.get(into), at, count);
    }

    private static VarHandle handle(Class<?> storage) {
        if (!resolved) {
            synchronized (IrisParticleIds.class) {
                if (!resolved) {
                    try {
                        ids = MethodHandles.privateLookupIn(storage, MethodHandles.lookup()).findVarHandle(storage, "iris$particleIds", int[].class);
                    } catch (ReflectiveOperationException ignored) {
                        // an Iris version without per-particle ids: nothing to copy
                    }
                    resolved = true;
                }
            }
        }
        return ids;
    }
}
