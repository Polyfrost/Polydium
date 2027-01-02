package org.polyfrost.polydium.compat

import com.mojang.logging.LogUtils
import java.util.Collections
import java.util.IdentityHashMap

object PolytoneMissingColormaps {
    private val LOGGER = LogUtils.getLogger()
    private const val UNTINTED = -1
    private const val OPAQUE = 0xFF000000.toInt()
    private val missing: MutableSet<Any> = Collections.synchronizedSet(Collections.newSetFromMap(IdentityHashMap()))

    @JvmStatic fun add(getter: Any) {
        missing.add(getter)
        if (!isIndexCompound(getter)) return
        try {
            val inner = getter.javaClass.getMethod("getGetters").invoke(getter) as Map<*, *>
            for (value in inner.values) {
                if (value != null && needsTexture(value)) add(value)
            }
        } catch (e: ReflectiveOperationException) {
            LOGGER.error("Could not read Polytone colormap {}", getter, e)
        }
    }

    @JvmStatic operator fun contains(getter: Any): Boolean = missing.contains(getter)

    @JvmStatic fun clear() = missing.clear()

    // Filling waits until every file is parsed, because a colormap only knows its fallback and default color by then.
    @JvmStatic fun fillAll() {
        for (getter in missing.toTypedArray()) {
            try {
                fill(getter)
            } catch (e: ReflectiveOperationException) {
                LOGGER.error("Could not fill Polytone colormap {}", getter, e)
            }
        }
        missing.clear()
    }

    private fun isIndexCompound(getter: Any): Boolean = getter.javaClass.simpleName == "IndexCompoundColorGetter"

    private fun needsTexture(getter: Any): Boolean = getter.javaClass.getMethod("needsToFillTexture").invoke(getter) as Boolean

    private fun fill(getter: Any) {
        if (isIndexCompound(getter) || !needsTexture(getter)) return
        val type = getter.javaClass
        val defaultColor = type.getDeclaredField("defaultColor")
        defaultColor.isAccessible = true
        val color = defaultColor.get(getter) as Int? ?: UNTINTED.also { defaultColor.set(getter, it) }
        val pixel = if (hasFallback(getter)) 0 else color or OPAQUE
        val acceptTexture = type.methods.firstOrNull { it.name == "acceptTexture" } ?: throw NoSuchMethodException("acceptTexture")
        val image = acceptTexture.parameterTypes[0].getConstructor(Array<IntArray>::class.java).newInstance(arrayOf(intArrayOf(pixel)))
        acceptTexture.invoke(getter, image)
    }

    private fun hasFallback(getter: Any): Boolean {
        val type = getter.javaClass
        val fallback = type.declaredFields.firstOrNull { it.name == "fallback" } ?: return false
        fallback.isAccessible = true
        val manager = Class.forName("${type.packageName}.ColormapsManager", false, type.classLoader)
        return fallback.get(getter) !== manager.getField("ORIGINAL_MARKER").get(null)
    }
}
