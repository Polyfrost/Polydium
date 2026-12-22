package org.polyfrost.polydium.compat;

import org.polyfrost.polydium.client.perf.FontGeneration;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

public final class TierTaggerNametagCache {
    private static final String[] PACKAGES = {"com.kevin.tiertagger.", "net.uku3lig.tiertagger."};
    private static final MethodType GETTER = MethodType.methodType(Object.class, Object.class);
    private static final AtomicInteger GENERATION = new AtomicInteger();
    private static final Handles HANDLES = handles();

    private TierTaggerNametagCache() {
    }

    public static void invalidate() {
        GENERATION.incrementAndGet();
    }

    public static Object cached(Holder display, Object player, UUID uuid, Object info) {
        return cached(HANDLES, display, player, uuid, info);
    }

    static Object cached(Handles handles, Holder display, Object player, UUID uuid, Object info) {
        if (handles == null) {
            return null;
        }
        try {
            Object config = handles.config.invoke();
            Object rankings = handles.tiers.get(uuid);
            int generation = GENERATION.get();
            int fontGeneration = FontGeneration.get();
            Entry entry = display.polydium$tierEntry();
            if (entry != null && entry.output != null && entry.input == info && entry.player == player && entry.rankings == rankings
                && entry.generation == generation && entry.fontGeneration == fontGeneration && entry.sameSettings(handles.settings, config)) {
                return entry.output;
            }
            display.polydium$setTierEntry(new Entry(info, player, rankings, generation, fontGeneration, snapshot(handles.settings, config)));
        } catch (Throwable ignored) {
            display.polydium$setTierEntry(null);
        }
        return null;
    }

    public static void store(Holder display, Object output) {
        Entry entry = display.polydium$tierEntry();
        if (entry != null && entry.output == null) {
            entry.output = output;
        }
    }

    private static Object[] snapshot(MethodHandle[] settings, Object config) throws Throwable {
        Object[] values = new Object[settings.length];
        for (int i = 0; i < settings.length; i++) {
            Object value = settings[i].invokeExact(config);
            if (value instanceof Map<?, ?> map) {
                value = new HashMap<>(map);
            } else if (value instanceof Collection<?> collection) {
                value = new ArrayList<>(collection);
            }
            values[i] = value;
        }
        return values;
    }

    private static Handles handles() {
        if (!Mods.loaded("tier-tagger") && !Mods.loaded("tiertagger")) {
            return null;
        }
        for (String pkg : PACKAGES) {
            try {
                ClassLoader loader = TierTaggerNametagCache.class.getClassLoader();
                Class<?> mod = Class.forName(pkg + "TierTagger", false, loader);
                Class<?> cache = Class.forName(pkg + "TierCache", false, loader);
                Class<?> configClass = Class.forName(pkg + "config.TierTaggerConfig", false, loader);
                MethodHandles.Lookup lookup = MethodHandles.lookup();

                Method getManager = mod.getMethod("getManager");
                Method getConfig = getManager.getReturnType().getMethod("getConfig");
                MethodHandle config = MethodHandles.filterReturnValue(lookup.unreflect(getManager), lookup.unreflect(getConfig))
                    .asType(MethodType.methodType(Object.class));

                Field tiersField = cache.getDeclaredField("TIERS");
                tiersField.setAccessible(true);
                Map<?, ?> tiers = (Map<?, ?>) tiersField.get(null);

                List<MethodHandle> settings = new ArrayList<>();
                for (Field field : configClass.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) {
                        continue;
                    }
                    field.setAccessible(true);
                    settings.add(lookup.unreflectGetter(field).asType(GETTER));
                }
                return new Handles(config, tiers, settings.toArray(new MethodHandle[0]));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            }
        }
        return null;
    }

    public interface Holder {
        Entry polydium$tierEntry();

        void polydium$setTierEntry(Entry entry);
    }

    record Handles(MethodHandle config, Map<?, ?> tiers, MethodHandle[] settings) {
    }

    public static final class Entry {
        private final Object input;
        private final Object player;
        private final Object rankings;
        private final int generation;
        private final int fontGeneration;
        private final Object[] settings;
        private Object output;

        private Entry(Object input, Object player, Object rankings, int generation, int fontGeneration, Object[] settings) {
            this.input = input;
            this.player = player;
            this.rankings = rankings;
            this.generation = generation;
            this.fontGeneration = fontGeneration;
            this.settings = settings;
        }

        private boolean sameSettings(MethodHandle[] handles, Object config) throws Throwable {
            for (int i = 0; i < handles.length; i++) {
                if (!Objects.equals(handles[i].invokeExact(config), settings[i])) {
                    return false;
                }
            }
            return true;
        }
    }
}
