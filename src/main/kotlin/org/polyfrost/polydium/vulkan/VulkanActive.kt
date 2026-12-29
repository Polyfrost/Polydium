package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import com.mojang.blaze3d.opengl.GlTexture
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
//? if >= 26.1
import com.mojang.blaze3d.systems.RenderSystem
import java.util.Collections
import java.util.IdentityHashMap

object VulkanActive {
    @JvmField var backend: VulkanBackend? = null

    @JvmStatic fun zZeroToOne(): Boolean {
        //? if >= 26.1 {
        return RenderSystem.getDevice().isZZeroToOne
        //?} else {
        /*return false
        *///?}
    }

    @JvmField var active = false

    @JvmField var integrated = false

    @JvmField var postPassScissor: Scissor? = null

    @JvmField val CULL_FRONT: MutableSet<RenderPipeline> = Collections.newSetFromMap(IdentityHashMap())

    @JvmField val COLOR_TARGETS = IdentityHashMap<RenderPipeline, Array<ColorTargetState>>()

    interface Scissor {
        fun x(): Int

        fun y(): Int

        fun width(): Int

        fun height(): Int
    }

    @JvmStatic fun textureId(texture: Any): Int = if (active) System.identityHashCode(texture) else texture.uncheckedCast<GlTexture>().glId()
}
