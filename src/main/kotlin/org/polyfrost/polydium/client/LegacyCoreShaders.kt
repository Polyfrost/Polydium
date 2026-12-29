package org.polyfrost.polydium.client

import java.util.regex.Pattern

//? if >= 26.3 {
import com.google.common.collect.MapMaker
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.ShaderSource
//?} else
//import com.mojang.renderpearl.api.pipeline.ShaderSource
import net.minecraft.client.renderer.ShaderManager
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.MultiPackResourceManager
import net.minecraft.server.packs.resources.Resource
import net.minecraft.server.packs.resources.ResourceManager
import org.slf4j.LoggerFactory

import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.TreeSet
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Function
import java.util.function.Supplier
//?}

object LegacyCoreShaders {
    private val LAYOUT_LOCATION = Pattern.compile("layout\\s*\\(\\s*location")

    @JvmStatic fun isLegacy(path: String, source: String): Boolean {
        if (source.contains("#moj_import")) return true
        if (path.endsWith(".glsl")) return source.contains("#version")
        if (path.endsWith(".vsh") || path.endsWith(".fsh")) return !LAYOUT_LOCATION.matcher(source).find()
        return false
    }

    //? if >= 26.3 {
    private val LOGGER = LoggerFactory.getLogger("Polydium")
    private val PENDING = ThreadLocal<Replacement?>()
    private val RELOADING = ThreadLocal<Map<Identifier, Resource>?>()
    private val FALLBACKS: MutableMap<ShaderSource, Fallback> = MapMaker().weakKeys().makeMap()

    private class Replacement(val files: Map<Identifier, Resource>, val packs: Set<String>)

    private class Fallback(val replacement: Replacement, private val loader: Supplier<ShaderManager.Configs>) {
        val failed: MutableSet<Any> = ConcurrentHashMap.newKeySet()
        val compiled: MutableSet<Any> = ConcurrentHashMap.newKeySet()
        private var configs: ShaderManager.Configs? = null
        private var closed = false

        @Synchronized
        fun get(): ShaderManager.Configs? {
            if (configs == null && !closed) {
                RELOADING.set(replacement.files)
                try {
                    configs = loader.get()
                } finally {
                    RELOADING.remove()
                }
            }
            return configs
        }

        @Synchronized
        fun close() {
            closed = true
            configs?.close()
            configs = null
        }
    }

    @JvmStatic fun files(files: Map<Identifier, Resource>, manager: ResourceManager): Map<Identifier, Resource> {
        RELOADING.get()?.let { return it }
        val packs = TreeSet<String>()
        val replaced = replaceLegacy(files, manager, packs)
        PENDING.set(if (packs.isEmpty()) null else Replacement(inMemory(replaced), packs))
        return files
    }

    @JvmStatic fun attach(configs: ShaderManager.Configs, loader: Supplier<ShaderManager.Configs>) {
        val replacement = PENDING.get()
        PENDING.remove()
        if (replacement != null) FALLBACKS[configs] = Fallback(replacement, loader)
    }

    @JvmStatic fun close(configs: ShaderSource) {
        FALLBACKS.remove(configs)?.close()
    }

    @JvmStatic fun isLoadingFallback(): Boolean = RELOADING.get() != null

    @JvmStatic fun hasFallback(source: ShaderSource): Boolean = FALLBACKS.containsKey(source)

    @JvmStatic fun <R : Any> retryFrontend(pipeline: Identifier, key: Any, source: ShaderSource, first: R?, again: Function<ShaderSource, R?>): R? {
        if (first != null) return first
        val fallback = FALLBACKS[source]
        if (fallback == null || key in fallback.failed) return null
        val result = fallback.get()?.let { again.apply(it) }
        if (result == null) {
            fallback.failed.add(key)
        } else {
            fallback.compiled.add(key)
            warnFallback(fallback, pipeline)
        }
        return result
    }

    @JvmStatic fun <R : Any> retry(pipeline: Identifier, key: Any, source: ShaderSource, first: Supplier<R?>, again: Function<ShaderSource, R?>): Supplier<R?> {
        val fallback = FALLBACKS[source]
        return Supplier {
            var result: R? = null
            var error: RuntimeException? = null
            try {
                result = first.get()
            } catch (e: RuntimeException) {
                error = e
            }
            if (result == null && fallback != null && key !in fallback.failed && key !in fallback.compiled) {
                try {
                    result = fallback.get()?.let { again.apply(it) }
                } catch (e: RuntimeException) {
                    LOGGER.error("Fallback shaders for pipeline {} failed too", pipeline, e)
                }
                if (result == null) fallback.failed.add(key) else warnFallback(fallback, pipeline)
            }
            if (result == null && error != null) throw error
            result
        }
    }

    private fun warnFallback(fallback: Fallback, pipeline: Identifier) {
        LOGGER.warn("Shaders from resource pack(s) {} don't compile for pipeline {}, using the ones from the packs below them instead", fallback.replacement.packs, pipeline)
    }

    private fun inMemory(files: Map<Identifier, Resource>): Map<Identifier, Resource> {
        val copy = HashMap<Identifier, Resource>()
        for ((location, resource) in files) {
            try {
                val bytes = resource.open().use { it.readAllBytes() }
                copy[location] = Resource(resource.source()) { ByteArrayInputStream(bytes) }
            } catch (e: IOException) {
                LOGGER.error("Failed to read shader source at {}", location, e)
            }
        }
        return copy
    }

    @JvmStatic fun replaceLegacy(files: Map<Identifier, Resource>, manager: ResourceManager, packs: MutableSet<String>): Map<Identifier, Resource> {
        val skipped = TreeSet<String>()
        var usable = files
        while (true) {
            val legacy = legacyOverrides(usable, manager, skipped)
            if (!skipped.addAll(legacy)) return usable
            if (packs.isEmpty()) packs.addAll(legacy)
            val below = manager.listPacks().filter { it.packId() !in skipped }.toList()
            usable = MultiPackResourceManager(PackType.CLIENT_RESOURCES, below).listResources("shaders") { true }
        }
    }

    private fun legacyOverrides(files: Map<Identifier, Resource>, manager: ResourceManager, skipped: Set<String>): Set<String> {
        val packs = TreeSet<String>()
        for ((location, resource) in files) {
            val id = resource.sourcePackId()
            if (id == "vanilla" || id in packs || !isLegacy(location, resource)) continue
            val overrides = manager.listPacks().anyMatch {
                it.packId() != id && it.packId() !in skipped && location.namespace in it.getNamespaces(PackType.CLIENT_RESOURCES) &&
                    it.getResource(PackType.CLIENT_RESOURCES, location) != null
            }
            if (overrides) packs.add(id)
        }
        return packs
    }

    private fun isLegacy(location: Identifier, resource: Resource): Boolean {
        return try {
            isLegacy(location.path, resource.readAllAsString())
        } catch (ignored: IOException) {
            true
        }
    }
    //?}
}
