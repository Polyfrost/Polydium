package org.polyfrost.polydium.compat

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.reflect.Modifier
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import org.polyfrost.polydium.client.perf.FontGeneration

// On Display.TextDisplay
interface TierTaggerNametagHolder {
    fun `polydium$tierEntry`(): TierTaggerNametagCache.Entry? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setTierEntry`(entry: TierTaggerNametagCache.Entry?) {
        throw UnsupportedOperationException()
    }
}

object TierTaggerNametagCache {
    private val PACKAGES = arrayOf("com.kevin.tiertagger.", "net.uku3lig.tiertagger.")
    private val GETTER = MethodType.methodType(Any::class.java, Any::class.java)
    private val GENERATION = AtomicInteger()
    private val HANDLES: Handles? = handles()

    @JvmStatic fun invalidate() {
        GENERATION.incrementAndGet()
    }

    @JvmStatic fun cached(display: TierTaggerNametagHolder, player: Any, uuid: UUID, info: Any): Any? = cached(HANDLES, display, player, uuid, info)

    internal fun cached(handles: Handles?, display: TierTaggerNametagHolder, player: Any, uuid: UUID, info: Any): Any? {
        if (handles == null) {
            return null
        }
        try {
            val config: Any? = handles.config.invoke()
            val rankings = handles.tiers[uuid]
            val generation = GENERATION.get()
            val fontGeneration = FontGeneration.get()
            val entry = display.`polydium$tierEntry`()
            if (entry?.output != null && entry.input === info && entry.player === player && entry.rankings === rankings
                && entry.generation == generation && entry.fontGeneration == fontGeneration && entry.sameSettings(handles.settings, config)) {
                return entry.output
            }
            display.`polydium$setTierEntry`(Entry(info, player, rankings, generation, fontGeneration, snapshot(handles.settings, config)))
        } catch (ignored: Throwable) {
            display.`polydium$setTierEntry`(null)
        }
        return null
    }

    @JvmStatic fun store(display: TierTaggerNametagHolder, output: Any?) {
        val entry = display.`polydium$tierEntry`()
        if (entry != null && entry.output == null) {
            entry.output = output
        }
    }

    private fun snapshot(settings: Array<MethodHandle>, config: Any?): Array<Any?> {
        val values = arrayOfNulls<Any>(settings.size)
        for (i in settings.indices) {
            val value: Any? = settings[i].invokeExact(config)
            values[i] = when (value) {
                is Map<*, *> -> HashMap(value)
                is Collection<*> -> ArrayList(value)
                else -> value
            }
        }
        return values
    }

    private fun handles(): Handles? {
        if (!Mods.loaded("tier-tagger") && !Mods.loaded("tiertagger")) {
            return null
        }
        for (pkg in PACKAGES) {
            try {
                return handles(pkg)
            } catch (ignored: ReflectiveOperationException) {
                continue
            } catch (ignored: RuntimeException) {
                continue
            } catch (ignored: LinkageError) {
                continue
            }
        }
        return null
    }

    private fun handles(pkg: String): Handles {
        val loader = TierTaggerNametagCache::class.java.classLoader
        val mod = Class.forName("${pkg}TierTagger", false, loader)
        val cache = Class.forName("${pkg}TierCache", false, loader)
        val configClass = Class.forName("${pkg}config.TierTaggerConfig", false, loader)
        val lookup = MethodHandles.lookup()

        val getManager = mod.getMethod("getManager")
        val getConfig = getManager.returnType.getMethod("getConfig")
        val config = MethodHandles.filterReturnValue(lookup.unreflect(getManager), lookup.unreflect(getConfig))
            .asType(MethodType.methodType(Any::class.java))

        val tiersField = cache.getDeclaredField("TIERS")
        tiersField.isAccessible = true
        val tiers = tiersField.get(null) as Map<*, *>

        val settings = ArrayList<MethodHandle>()
        for (field in configClass.declaredFields) {
            if (Modifier.isStatic(field.modifiers)) {
                continue
            }
            field.isAccessible = true
            settings.add(lookup.unreflectGetter(field).asType(GETTER))
        }
        return Handles(config, tiers, settings.toTypedArray())
    }

    internal class Handles(@JvmField val config: MethodHandle, @JvmField val tiers: Map<*, *>, @JvmField val settings: Array<MethodHandle>)

    class Entry internal constructor(
        @JvmField internal val input: Any,
        @JvmField internal val player: Any,
        @JvmField internal val rankings: Any?,
        @JvmField internal val generation: Int,
        @JvmField internal val fontGeneration: Int,
        private val settings: Array<Any?>,
    ) {
        @JvmField internal var output: Any? = null

        internal fun sameSettings(handles: Array<MethodHandle>, config: Any?): Boolean {
            for (i in handles.indices) {
                val value: Any? = handles[i].invokeExact(config)
                if (value != settings[i]) {
                    return false
                }
            }
            return true
        }
    }
}
