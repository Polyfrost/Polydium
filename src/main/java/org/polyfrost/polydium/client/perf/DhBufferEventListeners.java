package org.polyfrost.polydium.client.perf;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

/** Whether any mod listens to Distant Horizons' per-buffer render event. Render thread only. */
public final class DhBufferEventListeners {
    private static final Class<?> EVENT = event();
    private static final Map<?, ?> LISTENERS = EVENT == null ? null : listeners();

    private DhBufferEventListeners() {
    }

    /** True when the registry could not be read. */
    public static boolean mayExist() {
        return LISTENERS == null || LISTENERS.get(EVENT) instanceof List<?> bound && !bound.isEmpty();
    }

    private static Class<?> event() {
        try {
            return Class.forName("com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeBufferRenderEvent");
        } catch (ClassNotFoundException | LinkageError unknownDhVersion) {
            return null;
        }
    }

    private static Map<?, ?> listeners() {
        try {
            Class<?> injector = Class.forName("com.seibel.distanthorizons.coreapi.DependencyInjection.ApiEventInjector");
            Field dependencies = injector.getSuperclass().getDeclaredField("dependencies");
            dependencies.setAccessible(true);
            return (Map<?, ?>) dependencies.get(injector.getField("INSTANCE").get(null));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError unknownDhVersion) {
            return null;
        }
    }
}
