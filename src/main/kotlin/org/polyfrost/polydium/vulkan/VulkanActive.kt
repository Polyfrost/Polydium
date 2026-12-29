package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast
import org.polyfrost.polydium.early.GlRedirect

import com.mojang.blaze3d.opengl.GlDevice
import com.mojang.blaze3d.opengl.GlTexture
import com.mojang.renderpearl.api.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import java.util.Collections
import java.util.IdentityHashMap

object VulkanActive {
    @JvmField var backend: VulkanBackend? = null

    /**
     * Whether projection matrices map depth to 0 to 1. Vanilla only has OpenGL on these versions, so mods write their matrices
     * and shaders for its -1 to 1, and the vertex shaders get converted instead.
     */
    @JvmStatic fun zZeroToOne(): Boolean = false

    @JvmField var active = false

    /**
     * GLFW handle of the window that the device was made for.
     */
    @JvmField var window = 0L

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

    /**
     * Whether raw OpenGL calls do nothing, because the GPU lacks what translating them needs.
     */
    @JvmStatic fun withoutOpenGl(): Boolean = active && !GlRedirect.active

    @JvmStatic fun isOpenGl(device: Any?): Boolean = !active && device is GlDevice

    @JvmStatic fun textureId(texture: Any): Int = if (active) System.identityHashCode(texture) else texture.uncheckedCast<GlTexture>().glId()
}
