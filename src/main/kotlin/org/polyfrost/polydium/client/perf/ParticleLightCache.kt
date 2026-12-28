package org.polyfrost.polydium.client.perf

import net.minecraft.core.BlockPos
import org.slf4j.LoggerFactory

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.concurrent.ConcurrentHashMap

object ParticleLightCache {
    private var getter: MethodHandle? = null
    private var broken = false

    @JvmStatic fun prepare(engine: Any) {
        if (broken)
            return
        try {
            val get = getter ?: findGetter().also { getter = it }
            allocate(get.invoke(engine) as ConcurrentHashMap<*, *>)
        } catch (t: Throwable) {
            broken = true
            LoggerFactory.getLogger("polydium/perf").warn("Could not prepare Particle Core's light cache", t)
        }
    }

    // A new map has no table until the first write. Workers that all write first spin in Thread.yield until one of them
    // has allocated it, which takes long when that one is not running because every core is busy.
    @JvmStatic internal fun allocate(cache: ConcurrentHashMap<*, *>) {
        val map = cache.uncheckedCast<ConcurrentHashMap<Any, Any>>()
        if (map.putIfAbsent(BlockPos.ZERO, 0) == null)
            map.remove(BlockPos.ZERO)
    }

    private fun findGetter(): MethodHandle {
        val provider = Class.forName("me.fzzyhmstrs.particle_core.interfaces.CachedLightProvider", false, ParticleLightCache::class.java.classLoader)
        return MethodHandles.lookup().findVirtual(provider, "particle_core_getCache", MethodType.methodType(ConcurrentHashMap::class.java))
    }
}
