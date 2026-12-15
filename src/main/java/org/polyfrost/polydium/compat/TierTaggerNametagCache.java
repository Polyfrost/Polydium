package org.polyfrost.polydium.compat;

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
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class TierTaggerNametagCache {
    private static final String[] PACKAGES = {"com.kevin.tiertagger.", "net.uku3lig.tiertagger."};
    private static final MethodType GETTER = MethodType.methodType(Object.class, Object.class);
    private static final AtomicInteger GENERATION = new AtomicInteger();
    private static final Map<Object, Entry> ENTRIES = new WeakHashMap<>();
    private static final Handles HANDLES = handles();

    private static Object pendingDisplay;
    private static Entry pending;

    private TierTaggerNametagCache() {
    }

    public static void invalidate() {
        GENERATION.incrementAndGet();
    }

    public static Object cached(Object display, Object player, UUID uuid, Object info) {
        pendingDisplay = null;
        pending = null;
        if (HANDLES == null) {
            return null;
        }
        try {
            Object config = HANDLES.config.invoke();
            Object rankings = HANDLES.tiers.get(uuid);
            int generation = GENERATION.get();
            Entry entry = ENTRIES.get(display);
            if (entry != null && entry.input == info && entry.player == player && entry.rankings == rankings
                && entry.generation == generation && entry.sameSettings(config)) {
                return entry.output;
            }
            pendingDisplay = display;
            pending = new Entry(info, player, rankings, generation, snapshot(config));
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static void store(Object display, Object output) {
        Entry entry = pending;
        if (entry != null && pendingDisplay == display) {
            entry.output = output;
            ENTRIES.put(display, entry);
        }
        pendingDisplay = null;
        pending = null;
    }

    private static Object[] snapshot(Object config) throws Throwable {
        MethodHandle[] settings = HANDLES.settings;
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

    private record Handles(MethodHandle config, Map<?, ?> tiers, MethodHandle[] settings) {
    }

    private static final class Entry {
        final Object input;
        final Object player;
        final Object rankings;
        final int generation;
        final Object[] settings;
        Object output;

        Entry(Object input, Object player, Object rankings, int generation, Object[] settings) {
            this.input = input;
            this.player = player;
            this.rankings = rankings;
            this.generation = generation;
            this.settings = settings;
        }

        boolean sameSettings(Object config) throws Throwable {
            MethodHandle[] handles = HANDLES.settings;
            for (int i = 0; i < handles.length; i++) {
                if (!Objects.equals(handles[i].invokeExact(config), settings[i])) {
                    return false;
                }
            }
            return true;
        }
    }
}
