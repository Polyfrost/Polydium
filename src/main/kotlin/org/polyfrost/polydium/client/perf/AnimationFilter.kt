package org.polyfrost.polydium.client.perf

import java.util.function.Supplier

object AnimationFilter {
    @Suppress("UNCHECKED_CAST") // the settings come from another mod's untyped map
    @JvmStatic fun invert(lists: Any): Map<Any?, Supplier<Boolean>>? {
        if (lists !is Map<*, *>)
            return null
        val bySprite = HashMap<Any?, Supplier<Boolean>>()
        for (entry in lists.entries) {
            val setting = entry.key as? Supplier<*>
            val names = entry.value as? List<*>
            if (setting == null || names == null)
                return null
            for (name in names)
                bySprite.putIfAbsent(name, setting as Supplier<Boolean>)
        }
        return bySprite
    }

    @JvmStatic fun shouldAnimate(bySprite: Map<Any?, Supplier<Boolean>>, name: Any?): Boolean {
        val setting = bySprite[name]
        return setting == null || setting.get()
    }
}
