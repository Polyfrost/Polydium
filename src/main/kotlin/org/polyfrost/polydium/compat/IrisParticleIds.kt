package org.polyfrost.polydium.compat

import java.lang.invoke.MethodHandles
import java.lang.invoke.VarHandle

object IrisParticleIds {
    private val IRIS = Mods.loaded("iris")

    @Volatile private var resolved = false
    private var ids: VarHandle? = null

    @JvmStatic fun copy(from: Any, into: Any, at: Int, count: Int) {
        if (!IRIS)
            return
        val handle = handle(from.javaClass)
        if (handle == null)
            return
        System.arraycopy(handle.get(from) as IntArray, 0, handle.get(into) as IntArray, at, count)
    }

    private fun handle(storage: Class<*>): VarHandle? {
        if (!resolved) {
            synchronized(IrisParticleIds::class.java) {
                if (!resolved) {
                    try {
                        ids = MethodHandles.privateLookupIn(storage, MethodHandles.lookup()).findVarHandle(storage, "iris\$particleIds", IntArray::class.java)
                    } catch (ignored: ReflectiveOperationException) {
                        // an Iris version without per-particle ids: nothing to copy
                    }
                    resolved = true
                }
            }
        }
        return ids
    }
}
