package org.polyfrost.polydium.client;

import java.util.List;
import java.util.regex.Pattern;

//? if >= 26.3 {
import com.google.common.collect.MapMaker;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.ShaderSource;
//?} else
//import com.mojang.renderpearl.api.pipeline.ShaderSource;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Supplier;
//?}

public final class LegacyCoreShaders {
    private LegacyCoreShaders() {
    }

    private static final Pattern LAYOUT_LOCATION = Pattern.compile("layout\\s*\\(\\s*location");

    public static boolean isLegacy(String path, String source) {
        if (source.contains("#moj_import")) return true;
        if (path.endsWith(".glsl")) return source.contains("#version");
        if (path.endsWith(".vsh") || path.endsWith(".fsh")) return !LAYOUT_LOCATION.matcher(source).find();
        return false;
    }

    //? if >= 26.3 {
    private static final Logger LOGGER = LoggerFactory.getLogger("Polydium");
    private static final ThreadLocal<Replacement> PENDING = new ThreadLocal<>();
    private static final ThreadLocal<Map<Identifier, Resource>> RELOADING = new ThreadLocal<>();
    private static final Map<ShaderSource, Fallback> FALLBACKS = new MapMaker().weakKeys().makeMap();

    private record Replacement(Map<Identifier, Resource> files, Set<String> packs) {
    }

    private static final class Fallback {
        private final Replacement replacement;
        private final Supplier<ShaderManager.Configs> loader;
        private final Set<Object> failed = ConcurrentHashMap.newKeySet();
        private final Set<Object> compiled = ConcurrentHashMap.newKeySet();
        private ShaderManager.Configs configs;
        private boolean closed;

        private Fallback(Replacement replacement, Supplier<ShaderManager.Configs> loader) {
            this.replacement = replacement;
            this.loader = loader;
        }

        private synchronized ShaderManager.@Nullable Configs get() {
            if (this.configs == null && !this.closed) {
                RELOADING.set(this.replacement.files());
                try {
                    this.configs = this.loader.get();
                } finally {
                    RELOADING.remove();
                }
            }
            return this.configs;
        }

        private synchronized void close() {
            this.closed = true;
            if (this.configs != null) this.configs.close();
            this.configs = null;
        }
    }

    public static Map<Identifier, Resource> files(Map<Identifier, Resource> files, ResourceManager manager) {
        Map<Identifier, Resource> reloading = RELOADING.get();
        if (reloading != null) return reloading;
        Set<String> packs = new TreeSet<>();
        Map<Identifier, Resource> replaced = replaceLegacy(files, manager, packs);
        PENDING.set(packs.isEmpty() ? null : new Replacement(inMemory(replaced), packs));
        return files;
    }

    public static void attach(ShaderManager.Configs configs, Supplier<ShaderManager.Configs> loader) {
        Replacement replacement = PENDING.get();
        PENDING.remove();
        if (replacement != null) FALLBACKS.put(configs, new Fallback(replacement, loader));
    }

    public static void close(ShaderSource configs) {
        Fallback fallback = FALLBACKS.remove(configs);
        if (fallback != null) fallback.close();
    }

    public static boolean isLoadingFallback() {
        return RELOADING.get() != null;
    }

    public static boolean hasFallback(ShaderSource source) {
        return FALLBACKS.containsKey(source);
    }

    public static <R> @Nullable R retryFrontend(Identifier pipeline, Object key, ShaderSource source, @Nullable R first, Function<ShaderSource, @Nullable R> again) {
        Fallback fallback = first == null ? FALLBACKS.get(source) : null;
        if (fallback == null || fallback.failed.contains(key)) return first;
        ShaderManager.Configs configs = fallback.get();
        R result = configs == null ? null : again.apply(configs);
        if (result == null) {
            fallback.failed.add(key);
        } else {
            fallback.compiled.add(key);
            LOGGER.warn("Shaders from resource pack(s) {} don't compile for pipeline {}, using the ones from the packs below them instead", fallback.replacement.packs(), pipeline);
        }
        return result;
    }

    public static <R> Supplier<@Nullable R> retry(Identifier pipeline, Object key, ShaderSource source, Supplier<@Nullable R> first, Function<ShaderSource, @Nullable R> again) {
        Fallback fallback = FALLBACKS.get(source);
        return () -> {
            R result = null;
            RuntimeException error = null;
            try {
                result = first.get();
            } catch (RuntimeException e) {
                error = e;
            }
            if (result != null || fallback == null || fallback.failed.contains(key) || fallback.compiled.contains(key)) {
                if (error != null) throw error;
                return result;
            }
            try {
                ShaderManager.Configs configs = fallback.get();
                if (configs != null) result = again.apply(configs);
            } catch (RuntimeException e) {
                LOGGER.error("Fallback shaders for pipeline {} failed too", pipeline, e);
            }
            if (result != null) {
                LOGGER.warn("Shaders from resource pack(s) {} don't compile for pipeline {}, using the ones from the packs below them instead", fallback.replacement.packs(), pipeline);
                return result;
            }
            fallback.failed.add(key);
            if (error != null) throw error;
            return null;
        };
    }

    private static Map<Identifier, Resource> inMemory(Map<Identifier, Resource> files) {
        Map<Identifier, Resource> copy = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : files.entrySet()) {
            Resource resource = entry.getValue();
            try (InputStream in = resource.open()) {
                byte[] bytes = in.readAllBytes();
                copy.put(entry.getKey(), new Resource(resource.source(), () -> new ByteArrayInputStream(bytes)));
            } catch (IOException e) {
                LOGGER.error("Failed to read shader source at {}", entry.getKey(), e);
            }
        }
        return copy;
    }

    public static Map<Identifier, Resource> replaceLegacy(Map<Identifier, Resource> files, ResourceManager manager, Set<String> packs) {
        Set<String> skipped = new TreeSet<>();
        Map<Identifier, Resource> usable = files;
        while (true) {
            Set<String> legacy = legacyOverrides(usable, manager, skipped);
            if (legacy.isEmpty()) return usable;
            if (packs.isEmpty()) packs.addAll(legacy);
            skipped.addAll(legacy);
            List<PackResources> below = manager.listPacks().filter(pack -> !skipped.contains(pack.packId())).toList();
            usable = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, below).listResources("shaders", location -> true);
        }
    }

    private static Set<String> legacyOverrides(Map<Identifier, Resource> files, ResourceManager manager, Set<String> skipped) {
        Set<String> packs = new TreeSet<>();
        files.forEach((location, resource) -> {
            String id = resource.sourcePackId();
            if ("vanilla".equals(id) || packs.contains(id) || !isLegacy(location, resource)) return;
            boolean overrides = manager.listPacks().anyMatch(pack -> !pack.packId().equals(id) && !skipped.contains(pack.packId())
                && pack.getResource(PackType.CLIENT_RESOURCES, location) != null);
            if (overrides) packs.add(id);
        });
        return packs;
    }

    private static boolean isLegacy(Identifier location, Resource resource) {
        try {
            return isLegacy(location.getPath(), resource.readAllAsString());
        } catch (IOException e) {
            return true;
        }
    }
    //?}
}
