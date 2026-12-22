package org.polyfrost.polydium.client.perf;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class LitematicaToolMode {
    private static final MethodHandle TOOL_MODE = toolMode();

    private LitematicaToolMode() {
    }

    /** Rebuild mode shows its HUD lines without the tool in hand. True when the mode is unknown. */
    public static boolean mayBeRebuild() {
        try {
            return !((Object) TOOL_MODE.invokeExact() instanceof Enum<?> mode) || mode.name().equals("REBUILD");
        } catch (Throwable unknownLitematicaVersion) {
            return true;
        }
    }

    private static MethodHandle toolMode() {
        try {
            return MethodHandles.publicLookup()
                    .unreflect(Class.forName("fi.dy.masa.litematica.data.DataManager").getMethod("getToolMode"))
                    .asType(MethodType.methodType(Object.class));
        } catch (ReflectiveOperationException | LinkageError unknownLitematicaVersion) {
            return null;
        }
    }
}
