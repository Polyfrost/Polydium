package org.polyfrost.polydium.client.perf

//? if >= 1.21.5 {
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.PipelineCache
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline

object LazyPipelines {
    @Volatile private var remembered: List<PipelineCache.Key> = listOf()

    @Volatile private var compiled: Compiled? = null

    @JvmStatic fun remember() {
        discardCompiled()
        val cache = RenderSystem.currentPipelineCache
        remembered = if (cache == null) listOf() else java.util.List.copyOf(cache.cache.keys)
    }

    @JvmStatic fun takeRemembered(required: List<PipelineCache.Key>): List<PipelineCache.Key> {
        val lazy = remembered
        remembered = listOf()
        if (lazy.isEmpty()) {
            return lazy
        }
        val precompiled = HashSet<PipelineCache.Key>(required)
        val missing = ArrayList<PipelineCache.Key>()
        for (key in lazy) {
            if (!precompiled.contains(key)) {
                missing.add(key)
            }
        }
        return missing
    }

    @JvmStatic fun stash(keys: List<PipelineCache.Key>, pipelines: List<CompiledRenderPipeline?>) {
        discardCompiled()
        compiled = Compiled(keys, pipelines)
    }

    @JvmStatic fun insertCompiled() {
        val done = compiled
        compiled = null
        if (done == null) {
            return
        }
        val cache = RenderSystem.currentPipelineCache
        if (cache == null) {
            done.close()
            return
        }
        for (i in done.keys.indices) {
            val pipeline = done.pipelines[i]
            if (pipeline != null) {
                cache.insert(done.keys[i], pipeline)
            }
        }
    }

    @JvmStatic private fun discardCompiled() {
        val stale = compiled
        compiled = null
        stale?.close()
    }

    @JvmRecord private data class Compiled(val keys: List<PipelineCache.Key>, val pipelines: List<CompiledRenderPipeline?>) {
        fun close() {
            for (pipeline in this.pipelines) {
                pipeline?.close()
            }
        }
    }
}
//?} else {
/*//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.PipelineCache
import net.minecraft.client.Minecraft
//?} else {
/^import com.mojang.blaze3d.opengl.GlDevice
^///?}
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.renderer.pipeline.RenderPipelines

import java.util.Collections
import java.util.IdentityHashMap

object LazyPipelines {
    @Volatile private var remembered: List<RenderPipeline> = listOf()

    @JvmStatic fun remember() {
        //? if >= 26.3 {
        val cache = RenderSystem.currentPipelineCache
        if (cache == null) {
        //?} else if >= 26.1 {
        /^val cache = RenderSystem.getDevice().backend as? GlDevice
        // Polydium's Vulkan device is a GlDevice too, but without this map
        if (cache?.pipelineCache == null) {
        ^///?} else {
        /^val cache = RenderSystem.getDevice() as? GlDevice
        // Polydium's Vulkan device is a GlDevice too, but without this map
        if (cache?.pipelineCache == null) {
        ^///?}
            remembered = listOf()
            return
        }
        val registered = Collections.newSetFromMap(IdentityHashMap<RenderPipeline, Boolean>())
        //? if >= 26.3 {
        registered.addAll(RenderPipelines.requiredPipelines())
        registered.addAll(RenderPipelines.optionalPipelines())
        //?} else {
        /^registered.addAll(RenderPipelines.getStaticPipelines())
        ^///?}
        val lazy = ArrayList<RenderPipeline>()
        for (pipeline in cache./^? if >= 26.3 {^/cache/^?} else {^//^pipelineCache^//^?}^/.keys) {
            if (!registered.contains(pipeline)) {
                lazy.add(pipeline)
            }
        }
        remembered = lazy
    }

    //? if >= 26.3 {
    @JvmStatic fun needed(pipelines: List<RenderPipeline>): List<RenderPipeline> {
        val oit = Minecraft.getInstance().options.improvedTransparency().get()
        val info = RenderSystem.getDevice().deviceInfo
        val multidraw = info.limits().maxDrawIndirectDrawCount() > 0 && info.features().nonZeroFirstInstance() && !info.hintsAndWorkarounds().multiDrawIndirectHasKnownIssues()
        return pipelines.filter { pipeline ->
            val path = pipeline.location.path
            (oit || !path.startsWith("pipeline/oit_")) && (multidraw || !path.endsWith("_multidraw"))
        }
    }
    //?}

    @JvmStatic fun forget() {
        remembered = listOf()
    }

    @JvmStatic fun withRemembered(optional: List<RenderPipeline>): List<RenderPipeline> {
        val lazy = remembered
        remembered = listOf()
        if (lazy.isEmpty()) {
            return optional
        }
        val pipelines = ArrayList<RenderPipeline>(optional.size + lazy.size)
        pipelines.addAll(optional)
        pipelines.addAll(lazy)
        return pipelines
    }
}
*///?}
//?}
