package org.polyfrost.polydium.client.perf;

//? if >= 1.21.5 {
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.PipelineCache;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class LazyPipelines {
    private static volatile List<PipelineCache.Key> remembered = List.of();
    private static volatile Compiled compiled;

    private LazyPipelines() {
    }

    public static void remember() {
        discardCompiled();
        PipelineCache cache = RenderSystem.currentPipelineCache;
        remembered = cache == null ? List.of() : List.copyOf(cache.cache.keySet());
    }

    public static List<PipelineCache.Key> takeRemembered(List<PipelineCache.Key> required) {
        List<PipelineCache.Key> lazy = remembered;
        remembered = List.of();
        if (lazy.isEmpty()) {
            return lazy;
        }
        Set<PipelineCache.Key> precompiled = new HashSet<>(required);
        List<PipelineCache.Key> missing = new ArrayList<>();
        for (PipelineCache.Key key : lazy) {
            if (!precompiled.contains(key)) {
                missing.add(key);
            }
        }
        return missing;
    }

    public static void stash(List<PipelineCache.Key> keys, List<CompiledRenderPipeline> pipelines) {
        discardCompiled();
        compiled = new Compiled(keys, pipelines);
    }

    public static void insertCompiled() {
        Compiled done = compiled;
        compiled = null;
        if (done == null) {
            return;
        }
        PipelineCache cache = RenderSystem.currentPipelineCache;
        if (cache == null) {
            done.close();
            return;
        }
        for (int i = 0; i < done.keys.size(); i++) {
            CompiledRenderPipeline pipeline = done.pipelines.get(i);
            if (pipeline != null) {
                cache.insert(done.keys.get(i), pipeline);
            }
        }
    }

    private static void discardCompiled() {
        Compiled stale = compiled;
        compiled = null;
        if (stale != null) {
            stale.close();
        }
    }

    private record Compiled(List<PipelineCache.Key> keys, List<CompiledRenderPipeline> pipelines) {
        void close() {
            for (CompiledRenderPipeline pipeline : this.pipelines) {
                if (pipeline != null) {
                    pipeline.close();
                }
            }
        }
    }
}
//?} else {
/*//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.PipelineCache;
//?} else {
/^import com.mojang.renderpearl.backend.opengl.GlDevice;
^///?}
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.pipeline.RenderPipelines;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public final class LazyPipelines {
    private static volatile List<RenderPipeline> remembered = List.of();

    private LazyPipelines() {
    }

    public static void remember() {
        //? if >= 26.3 {
        PipelineCache cache = RenderSystem.currentPipelineCache;
        if (cache == null) {
        //?} else if >= 26.1 {
        /^if (!(RenderSystem.getDevice().backend instanceof GlDevice cache)) {
        ^///?} else {
        /^if (!(RenderSystem.getDevice() instanceof GlDevice cache)) {
        ^///?}
            remembered = List.of();
            return;
        }
        Set<RenderPipeline> registered = Collections.newSetFromMap(new IdentityHashMap<>());
        //? if >= 26.3 {
        registered.addAll(RenderPipelines.requiredPipelines());
        registered.addAll(RenderPipelines.optionalPipelines());
        //?} else {
        /^registered.addAll(RenderPipelines.getStaticPipelines());
        ^///?}
        List<RenderPipeline> lazy = new ArrayList<>();
        for (RenderPipeline pipeline : cache./^? if >= 26.3 {^/cache/^?} else {^//^pipelineCache^//^?}^/.keySet()) {
            if (!registered.contains(pipeline)) {
                lazy.add(pipeline);
            }
        }
        remembered = lazy;
    }

    public static void forget() {
        remembered = List.of();
    }

    public static List<RenderPipeline> withRemembered(List<RenderPipeline> optional) {
        List<RenderPipeline> lazy = remembered;
        remembered = List.of();
        if (lazy.isEmpty()) {
            return optional;
        }
        List<RenderPipeline> pipelines = new ArrayList<>(optional.size() + lazy.size());
        pipelines.addAll(optional);
        pipelines.addAll(lazy);
        return pipelines;
    }
}
*///?}
//?}
