package org.polyfrost.polydium.client;

import java.util.List;
import java.util.regex.Pattern;

//? if >= 26.3 {
import com.google.common.collect.MapMaker;
import com.mojang.datafixers.util.Pair;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.ShaderSource;
//?} else
//import com.mojang.renderpearl.api.pipeline.ShaderSource;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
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

    public static int fallbackIndex(String path, List<String> sources) {
        for (int i = sources.size() - 2; i >= 0; i--) {
            if (!isLegacy(path, sources.get(i))) return i;
        }
        return -1;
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
        private final ResourceManager manager;
        private final Function<ResourceManager, ShaderManager.Configs> loader;
        private final Set<Pair<Identifier, Object>> failed = ConcurrentHashMap.newKeySet();
        private ShaderManager.Configs configs;
        private boolean closed;

        private Fallback(Replacement replacement, ResourceManager manager, Function<ResourceManager, ShaderManager.Configs> loader) {
            this.replacement = replacement;
            this.manager = manager;
            this.loader = loader;
        }

        private synchronized ShaderManager.@Nullable Configs get() {
            if (this.configs == null && !this.closed) {
                RELOADING.set(this.replacement.files());
                try {
                    this.configs = this.loader.apply(this.manager);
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

    public static void attach(ShaderManager.Configs configs, ResourceManager manager, Function<ResourceManager, ShaderManager.Configs> loader) {
        Replacement replacement = PENDING.get();
        PENDING.remove();
        if (replacement != null) FALLBACKS.put(configs, new Fallback(replacement, manager, loader));
    }

    public static void close(ShaderSource configs) {
        Fallback fallback = FALLBACKS.remove(configs);
        if (fallback != null) fallback.close();
    }

    public static boolean hasFallback(ShaderSource source) {
        return FALLBACKS.containsKey(source);
    }

    public static <R> Supplier<@Nullable R> retry(Identifier pipeline, Object variant, ShaderSource source, Supplier<@Nullable R> first, Function<ShaderSource, @Nullable R> again) {
        Fallback fallback = FALLBACKS.get(source);
        Pair<Identifier, Object> key = Pair.of(pipeline, variant);
        return () -> {
            R result = null;
            RuntimeException error = null;
            try {
                result = first.get();
            } catch (RuntimeException e) {
                error = e;
            }
            if (result != null || fallback == null || fallback.failed.contains(key)) {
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

    // The pack files may be closed by the time a pipeline first fails, so the fallback keeps its own copy.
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

    private static Map<Identifier, Resource> replaceLegacy(Map<Identifier, Resource> files, ResourceManager manager, Set<String> packs) {
        Map<Identifier, Resource> result = null;
        for (Map.Entry<Identifier, Resource> entry : files.entrySet()) {
            Identifier location = entry.getKey();
            Resource top = entry.getValue();
            if ("vanilla".equals(top.sourcePackId())) continue;
            Resource fallback = fallback(location, top, manager);
            if (fallback == null) continue;
            packs.add(top.sourcePackId());
            if (result == null) result = new HashMap<>(files);
            result.put(location, fallback);
        }
        return result == null ? files : result;
    }

    private static @Nullable Resource fallback(Identifier location, Resource top, ResourceManager manager) {
        String path = location.getPath();
        try {
            if (!isLegacy(path, top.readAllAsString())) return null;
            List<Resource> stack = manager.getResourceStack(location);
            List<String> sources = new ArrayList<>(stack.size());
            for (Resource resource : stack) sources.add(resource.readAllAsString());
            int index = fallbackIndex(path, sources);
            return index < 0 ? null : stack.get(index);
        } catch (IOException e) {
            return null;
        }
    }
    //?}
}
