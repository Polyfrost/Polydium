package org.polyfrost.polydium.client;

import java.util.regex.Pattern;

//? if >= 26.3 {
import com.google.common.collect.MapMaker;
import com.mojang.renderpearl.api.pipeline.ShaderType;
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.ShaderSource;
//?} else
//import com.mojang.renderpearl.api.pipeline.ShaderSource;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.ShaderSourcePatches;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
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
    private static final ThreadLocal<Fallbacks> PENDING = new ThreadLocal<>();
    private static final Map<ShaderSource, Fallbacks> BY_SOURCE = new MapMaker().weakKeys().makeMap();

    private record Layer(Identifier location, String source) {
    }

    private record Lower(String topPack, @Nullable Layer fix, Layer lowest) {
    }

    private record ShaderKey(Identifier id, ShaderType type) {
    }

    private record Fallbacks(Map<ShaderKey, Lower> shaders, Map<Identifier, Lower> includes, boolean anyFix) {
    }

    public static void collect(Map<Identifier, Resource> files, ResourceManager manager) {
        Map<ShaderKey, Lower> shaders = new HashMap<>();
        Map<Identifier, Lower> includes = new HashMap<>();
        boolean anyFix = false;
        for (Map.Entry<Identifier, Resource> entry : files.entrySet()) {
            Identifier location = entry.getKey();
            Resource top = entry.getValue();
            if ("vanilla".equals(top.sourcePackId())) continue;
            boolean include = ShaderManager.SHADER_INCLUDE_CONVERTER.matches(location);
            ShaderKey key = include ? null : shaderKey(location);
            if (!include && key == null) continue;
            Lower lower = lower(location, top, manager.getResourceStack(location));
            if (lower == null) continue;
            anyFix |= lower.fix() != null;
            if (include) {
                includes.put(ShaderManager.SHADER_INCLUDE_CONVERTER.fileToId(location).withSuffix(".glsl"), lower);
            } else {
                shaders.put(key, lower);
            }
        }
        PENDING.set(shaders.isEmpty() && includes.isEmpty() ? null : new Fallbacks(shaders, includes, anyFix));
    }

    public static void attach(ShaderSource configs) {
        Fallbacks fallbacks = PENDING.get();
        PENDING.remove();
        if (fallbacks != null) BY_SOURCE.put(configs, fallbacks);
    }

    public static <T> @Nullable T compile(Identifier pipeline, ShaderSource source, Function<ShaderSource, @Nullable T> build) {
        T result = build.apply(source);
        Fallbacks fallbacks = result == null ? BY_SOURCE.get(source) : null;
        if (fallbacks == null) return result;
        if (fallbacks.anyFix()) result = attempt(pipeline, source, fallbacks, false, build);
        return result != null ? result : attempt(pipeline, source, fallbacks, true, build);
    }

    private static <T> @Nullable T attempt(Identifier pipeline, ShaderSource source, Fallbacks fallbacks, boolean lowest, Function<ShaderSource, @Nullable T> build) {
        try (FallbackSource fallback = new FallbackSource(source, fallbacks, lowest)) {
            T result = build.apply(fallback);
            if (result != null && !fallback.packs.isEmpty()) {
                LOGGER.warn("Resource pack shaders from {} used by pipeline {} don't compile on this version, using the ones from the packs below them instead", fallback.packs, pipeline);
            }
            return result;
        }
    }

    private static @Nullable Lower lower(Identifier location, Resource top, List<Resource> stack) {
        if (stack.size() < 2) return null;
        Layer lowest = read(location, stack.get(0));
        if (lowest == null) return null;
        Layer fix = null;
        Layer topLayer = read(location, top);
        if (topLayer != null && isLegacy(location.getPath(), topLayer.source())) {
            for (int i = stack.size() - 2; i >= 0 && fix == null; i--) {
                Layer layer = read(location, stack.get(i));
                if (layer != null && !isLegacy(location.getPath(), layer.source())) fix = layer;
            }
        }
        return new Lower(top.sourcePackId(), fix, lowest);
    }

    private static @Nullable ShaderKey shaderKey(Identifier location) {
        String path = location.getPath();
        if (!path.startsWith("shaders/")) return null;
        for (ShaderType type : ShaderType.values()) {
            //? if >= 26.4 {
            String extension = type.getExtension();
            //?} else {
            /*String extension = type == ShaderType.VERTEX ? ".vsh" : ".fsh";
            *///?}
            if (path.endsWith(extension)) {
                return new ShaderKey(location.withPath(path.substring("shaders/".length(), path.length() - extension.length())), type);
            }
        }
        return null;
    }

    private static @Nullable Layer read(Identifier location, Resource resource) {
        try {
            return new Layer(location, resource.readAllAsString());
        } catch (IOException e) {
            return null;
        }
    }

    private static final class FallbackSource implements ShaderSource {
        private final ShaderSource delegate;
        private final Fallbacks fallbacks;
        private final boolean lowest;
        private final Set<String> packs = new TreeSet<>();
        private final Map<Identifier, CachedIncludeSource> created = new HashMap<>();

        private FallbackSource(ShaderSource delegate, Fallbacks fallbacks, boolean lowest) {
            this.delegate = delegate;
            this.fallbacks = fallbacks;
            this.lowest = lowest;
        }

        private @Nullable Layer pick(@Nullable Lower lower) {
            if (lower == null) return null;
            Layer layer = this.lowest ? lower.lowest() : lower.fix();
            if (layer != null) this.packs.add(lower.topPack());
            return layer;
        }

        @Override
        public @Nullable String getShader(Identifier id, ShaderType type) {
            Layer layer = pick(this.fallbacks.shaders().get(new ShaderKey(id, type)));
            return layer == null ? this.delegate.getShader(id, type) : ShaderSourcePatches.patch(layer.location(), layer.source(), false);
        }

        @Override
        public @Nullable CachedIncludeSource getInclude(Identifier id) {
            Layer layer = pick(this.fallbacks.includes().get(id));
            if (layer == null) return this.delegate.getInclude(id);
            return this.created.computeIfAbsent(id, key -> CachedIncludeSource.create(key, layer.source()));
        }

        @Override
        public void close() {
            this.created.values().forEach(CachedIncludeSource::close);
        }
    }
    //?}
}
