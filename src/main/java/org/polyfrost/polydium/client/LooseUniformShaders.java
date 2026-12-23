package org.polyfrost.polydium.client;

import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

//? if >= 1.21.11 && < 26.3 {
/*import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
*///?}

/**
 * Finds pack core shaders that still read {@code ProjMat} or {@code ColorModulator} as loose uniforms. The game only
 * supplies those through uniform blocks, so the loose ones stay zero: the shader compiles but draws nothing.
 */
public final class LooseUniformShaders {
    private static final Pattern COMMENT = Pattern.compile("/\\*[\\s\\S]*?\\*/|//[^\\n]*");
    private static final Uniform PROJECTION = new Uniform("ProjMat");
    private static final Uniform COLOR = new Uniform("ColorModulator");

    private LooseUniformShaders() {
    }

    private record Uniform(String name, Pattern declaration, Pattern factor) {
        // A declaration with an initializer keeps that value, and one followed by a closing brace is a block member.
        // Only a use as a factor counts, since any other use may still give a visible result with zero.
        private Uniform(String name) {
            this(name,
                Pattern.compile("\\buniform\\s+(?:(?:lowp|mediump|highp)\\s+)?\\w+\\s+(?:\\w+\\s*,\\s*)*" + name + "\\s*[,;](?![^{}]*})"),
                Pattern.compile("\\*=?\\s*" + name + "\\b(?!\\s*[.\\[])|\\b" + name + "\\s*\\*"));
        }
    }

    public record Layer<R>(String pack, boolean broken, R resource) {
    }

    public static boolean isBroken(String path, String source) {
        Uniform uniform = path.endsWith(".vsh") ? PROJECTION : path.endsWith(".fsh") ? COLOR : null;
        if (uniform == null || !source.contains(uniform.name())) return false;
        String code = unconditionalCode(source);
        return uniform.declaration().matcher(code).find() && uniform.factor().matcher(code).find();
    }

    // Code inside #if may be off, for example in a shader written for several game versions.
    private static String unconditionalCode(String source) {
        StringBuilder out = new StringBuilder();
        int depth = 0;
        for (String line : GlslLines.joinContinuations(COMMENT.matcher(source).replaceAll(" ")).split("\n")) {
            String trimmed = line.strip();
            if (trimmed.startsWith("#")) {
                String directive = trimmed.substring(1).stripLeading();
                if (directive.startsWith("if")) depth++;
                else if (directive.startsWith("endif")) depth--;
            } else if (depth == 0) {
                out.append(line).append('\n');
            }
        }
        return out.toString();
    }

    /**
     * Picks the top resource of every stack (lowest pack first) without the packs that have a broken shader in any of
     * them, so a vertex and fragment shader written for each other are dropped together.
     *
     * @return null if a stack has nothing left
     */
    public static <K, R> @Nullable Map<K, R> pick(Map<K, List<Layer<R>>> stacks) {
        Set<String> skipped = new HashSet<>();
        while (true) {
            Map<K, R> picked = new LinkedHashMap<>();
            boolean broken = false;
            for (Map.Entry<K, List<Layer<R>>> entry : stacks.entrySet()) {
                Layer<R> top = null;
                for (Layer<R> layer : entry.getValue()) {
                    if (!skipped.contains(layer.pack())) top = layer;
                }
                if (top == null) return null;
                if (top.broken()) {
                    skipped.add(top.pack());
                    broken = true;
                }
                picked.put(entry.getKey(), top.resource());
            }
            if (!broken) return picked;
        }
    }

    //? if >= 1.21.11 && < 26.3 {
    /*private static final Logger LOGGER = LoggerFactory.getLogger("Polydium");

    public static Map<Identifier, Resource> replaceBroken(Map<Identifier, Resource> files, ResourceManager manager) {
        Map<Identifier, Resource> result = new HashMap<>(files);
        files.forEach((location, top) -> {
            String path = location.getPath();
            if (!location.getNamespace().equals("minecraft") || !path.startsWith("shaders/core/") || !isBroken(location, top)) return;

            String name = path.substring(0, path.length() - ".vsh".length());
            Map<Identifier, List<Layer<Resource>>> stacks = new LinkedHashMap<>();
            for (String extension : List.of(".vsh", ".fsh")) {
                Identifier file = location.withPath(name + extension);
                if (!files.containsKey(file)) continue;
                List<Layer<Resource>> layers = new ArrayList<>();
                for (Resource resource : manager.getResourceStack(file)) {
                    layers.add(new Layer<>(resource.sourcePackId(), isBroken(file, resource), resource));
                }
                stacks.put(file, layers);
            }

            Map<Identifier, Resource> picked = pick(stacks);
            if (picked == null) return;
            LOGGER.warn("Shader {} from resource pack {} is made for an older Minecraft version and draws nothing, using the one from {} instead", location, top.sourcePackId(), picked.get(location).sourcePackId());
            result.putAll(picked);
        });
        return result;
    }

    private static boolean isBroken(Identifier location, Resource resource) {
        if (resource.sourcePackId().equals("vanilla")) return false;
        try (Reader reader = resource.openAsReader()) {
            return isBroken(location.getPath(), IOUtils.toString(reader));
        } catch (IOException e) {
            return false;
        }
    }
    *///?}
}
