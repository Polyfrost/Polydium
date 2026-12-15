package org.polyfrost.polydium.client;

//? if >= 26.3 {
import com.google.common.collect.MapMaker;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.util.ShaderCompileException;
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

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
//?}

public final class LegacyCoreShaders {
    private LegacyCoreShaders() {
    }

    //? if >= 26.3 {
    private static final Logger LOGGER = LoggerFactory.getLogger("Polydium");
    private static final ThreadLocal<Fallbacks> PENDING = new ThreadLocal<>();
    private static final Map<ShaderSource, Fallbacks> BY_SOURCE = new MapMaker().weakKeys().makeMap();

    public interface Compile<T> {
        T compile(String source, ShaderSource shaderSource) throws ShaderCompileException;
    }

    private record Fallback(String packId, String source) {
    }

    private record ShaderKey(String name, ShaderType type) {
    }

    private record Fallbacks(Map<ShaderKey, String> topPacks, Map<ShaderKey, List<Fallback>> shaders, Map<Identifier, Fallback> includes) {
    }

    public static void collect(Map<Identifier, Resource> files, ResourceManager manager) {
        Map<ShaderKey, String> topPacks = new HashMap<>();
        Map<ShaderKey, List<Fallback>> shaders = new HashMap<>();
        Map<Identifier, Fallback> includes = new HashMap<>();
        for (Map.Entry<Identifier, Resource> entry : files.entrySet()) {
            Identifier location = entry.getKey();
            if ("vanilla".equals(entry.getValue().sourcePackId())) continue;
            if (ShaderManager.SHADER_INCLUDE_CONVERTER.matches(location)) {
                List<Resource> stack = manager.getResourceStack(location);
                if (stack.size() < 2) continue;
                Fallback fallback = read(stack.get(stack.size() - 2));
                if (fallback != null) {
                    includes.put(ShaderManager.SHADER_INCLUDE_CONVERTER.fileToId(location).withSuffix(".glsl"), fallback);
                }
                continue;
            }
            ShaderKey key = shaderKey(location);
            if (key == null) continue;
            List<Resource> stack = manager.getResourceStack(location);
            List<Fallback> lower = new ArrayList<>();
            for (int i = stack.size() - 2; i >= 0; i--) {
                Fallback fallback = read(stack.get(i));
                if (fallback != null) lower.add(fallback);
            }
            if (lower.isEmpty()) continue;
            topPacks.put(key, entry.getValue().sourcePackId());
            shaders.put(key, lower);
        }
        PENDING.set(shaders.isEmpty() && includes.isEmpty() ? null : new Fallbacks(topPacks, shaders, includes));
    }

    public static void attach(ShaderSource configs) {
        Fallbacks fallbacks = PENDING.get();
        PENDING.remove();
        if (fallbacks != null) BY_SOURCE.put(configs, fallbacks);
    }

    public static <T> T compile(String name, String source, ShaderType type, ShaderSource shaderSource, Compile<T> compile) throws ShaderCompileException {
        try {
            return compile.compile(source, shaderSource);
        } catch (ShaderCompileException e) {
            Fallbacks fallbacks = shaderSource == null ? null : BY_SOURCE.get(shaderSource);
            if (fallbacks == null) throw e;
            ShaderKey key = new ShaderKey(name, type);
            List<Fallback> lower = fallbacks.shaders().getOrDefault(key, List.of());
            for (Fallback fallback : lower) {
                T result = tryCompile(compile, fallback.source(), shaderSource);
                if (result != null) {
                    LOGGER.warn("Resource pack {} has a {} shader {} that doesn't compile on this version, using the one from {} instead: {}", fallbacks.topPacks().get(key), type, name, fallback.packId(), firstLine(e));
                    return result;
                }
            }
            if (!fallbacks.includes().isEmpty()) {
                try (FallbackIncludes includes = new FallbackIncludes(shaderSource, fallbacks.includes())) {
                    T result = tryCompile(compile, source, includes);
                    for (int i = 0; result == null && i < lower.size(); i++) {
                        result = tryCompile(compile, lower.get(i).source(), includes);
                    }
                    if (result != null) {
                        LOGGER.warn("Resource pack shader includes used by {} shader {} don't compile on this version, using the ones from the packs below them instead: {}", type, name, firstLine(e));
                        return result;
                    }
                }
            }
            throw e;
        }
    }

    private static <T> @Nullable T tryCompile(Compile<T> compile, String source, ShaderSource shaderSource) {
        try {
            return compile.compile(source, shaderSource);
        } catch (ShaderCompileException e) {
            return null;
        }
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
                String id = path.substring("shaders/".length(), path.length() - extension.length());
                return new ShaderKey(location.withPath(id).toString(), type);
            }
        }
        return null;
    }

    private static @Nullable Fallback read(Resource resource) {
        try {
            return new Fallback(resource.sourcePackId(), resource.readAllAsString());
        } catch (IOException e) {
            return null;
        }
    }

    private static String firstLine(Exception e) {
        String message = String.valueOf(e.getMessage()).strip();
        int newline = message.indexOf('\n');
        return newline < 0 ? message : message.substring(0, newline);
    }

    private static final class FallbackIncludes implements ShaderSource {
        private final ShaderSource delegate;
        private final Map<Identifier, Fallback> fallbacks;
        private final Map<Identifier, CachedIncludeSource> created = new HashMap<>();

        private FallbackIncludes(ShaderSource delegate, Map<Identifier, Fallback> fallbacks) {
            this.delegate = delegate;
            this.fallbacks = fallbacks;
        }

        @Override
        public @Nullable String getShader(Identifier id, ShaderType type) {
            return this.delegate.getShader(id, type);
        }

        @Override
        public @Nullable CachedIncludeSource getInclude(Identifier id) {
            Fallback fallback = this.fallbacks.get(id);
            if (fallback == null) return this.delegate.getInclude(id);
            return this.created.computeIfAbsent(id, key -> CachedIncludeSource.create(key, fallback.source()));
        }

        @Override
        public void close() {
            this.created.values().forEach(CachedIncludeSource::close);
            this.created.clear();
        }
    }
    //?}
}
