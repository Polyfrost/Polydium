package org.polyfrost.polydium.vulkan

import net.minecraft.resources.Identifier

object DistantHorizonsVulkan {
    @JvmStatic internal fun shader(id: Identifier, initialSource: String?): String? {
        if (initialSource == null || id.namespace != "distanthorizons")
            return initialSource
        return initialSource.replace("dFdxFine(", "dFdx(").replace("dFdyFine(", "dFdy(")
    }
}
