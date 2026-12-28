package org.polyfrost.polydium.vulkan

import net.minecraft.resources.Identifier

object DistantHorizonsVulkan {
    @JvmStatic internal fun shader(id: Identifier, initialSource: String?): String? {
        var source = initialSource
        if (source == null || id.namespace != "distanthorizons")
            return source

        source = source.replace("dFdxFine(", "dFdx(").replace("dFdyFine(", "dFdy(")
        if (!VulkanActive.zZeroToOne())
            return source
        return source.replace("ndc.xyz = ndc.xyz * 2.0 - 1.0;", "ndc.xy = ndc.xy * 2.0 - 1.0;")
            .replace(Regex("vec4\\((\\w+) \\* 2\\.0 - 1\\.0, 1\\.0\\)"), "vec4(\$1.xy * 2.0 - 1.0, \$1.z, 1.0)")
    }

    @JvmStatic fun m22(nearClip: Float, farClip: Float): Float = farClip / (nearClip - farClip)

    @JvmStatic fun m23(nearClip: Float, farClip: Float): Float = farClip * nearClip / (nearClip - farClip)
}
