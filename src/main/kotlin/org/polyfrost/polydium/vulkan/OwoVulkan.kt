package org.polyfrost.polydium.vulkan

import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.renderpearl.api.commands.CommandEncoder
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.logging.LogUtils
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import net.minecraft.client.gui.render.GuiRenderer
import net.minecraft.client.gui.render.TextureSetup
import org.lwjgl.glfw.GLFW
import org.polyfrost.polydium.vulkan.compat.GpuSurface
import org.polyfrost.polydium.vulkan.compat.SurfaceException
import org.slf4j.Logger

object OwoVulkan {
    private val BLUR_SETUP_OF: MethodHandle
    private val INPUT: MethodHandle

    init {
        try {
            val lookup = MethodHandles.lookup()
            val blur = Class.forName("io.wispforest.owo.ui.renderstate.BlurQuadElementRenderState")
            BLUR_SETUP_OF = lookup.findStatic(blur, "getBlurSetupOf", MethodType.methodType(Class.forName("${blur.name}\$BlurSetup"), TextureSetup::class.java))
                .asType(MethodType.methodType(Any::class.java, TextureSetup::class.java))
            INPUT = lookup.findStaticGetter(blur, "input", RenderTarget::class.java)
        } catch (e: ReflectiveOperationException) {
            throw ExceptionInInitializerError(e)
        }
    }

    @JvmStatic fun isBlur(draw: Any): Boolean {
        try {
            return BLUR_SETUP_OF.invokeExact((draw as GuiRenderer.Draw).textureSetup) != null
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic fun blurInput(): RenderTarget {
        try {
            return INPUT.invokeExact() as RenderTarget
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmStatic fun setInRenderPass(backend: Any, inRenderPass: Boolean) {
        if (!VulkanActive.active) GlHolder.set(backend, inRenderPass)
    }

    @JvmStatic fun copyTextureToTexture(
        encoder: CommandEncoder, source: GpuTexture, destination: GpuTexture, mipLevel: Int, destX: Int, destY: Int, sourceX: Int, sourceY: Int, width: Int, height: Int
    ) {
        if (!VulkanActive.active) encoder.copyTextureToTexture(source, destination, mipLevel, destX, destY, sourceX, sourceY, width, height)
    }

    private val LOGGER = LogUtils.getLogger()
    private val BRAID_SURFACES: MutableMap<Long, BraidSurface> = HashMap()

    private class BraidSurface(window: Long) {
        @JvmField val surface: GpuSurface

        @JvmField var valid = false

        init {
            this.surface = GpuSurface(VulkanGpuSurface(VulkanDevice.current(), window))
        }
    }

    @JvmStatic fun braidCreateWindow(width: Int, height: Int, title: String): Long {
        GLFW.glfwWindowHint(GLFW.GLFW_CLIENT_API, GLFW.GLFW_NO_API)
        val handle = GLFW.glfwCreateWindow(width, height, title, 0L, 0L)
        if (handle == 0L) {
            throw UnsupportedOperationException("Failed to create a GLFW window")
        }
        return handle
    }

    @JvmStatic fun braidResize(window: Long) {
        val braid = BRAID_SURFACES[window]
        if (braid != null) braid.valid = false
    }

    @JvmStatic fun braidPresent(window: Long, target: RenderTarget) {
        val width = IntArray(1)
        val height = IntArray(1)
        GLFW.glfwGetFramebufferSize(window, width, height)
        if (width[0] == 0 || height[0] == 0) return

        val braid = BRAID_SURFACES.computeIfAbsent(window) { BraidSurface(it) }
        if (!braid.valid || braid.surface.isSuboptimal()) {
            try {
                braid.surface.configure(GpuSurface.Configuration(width[0], height[0], GpuSurface.PresentMode.getSupportedVsyncMode(braid.surface.supportedPresentModes(), false)))
                braid.valid = true
            } catch (e: SurfaceException) {
                LOGGER.warn("Failed to resize braid window")
                return
            }
        }

        val encoder = VulkanDevice.current().createCommandEncoder()
        if (encoder.isInRenderPass()) {
            throw IllegalStateException("Close the existing render pass before presenting with a command encoder")
        }

        try {
            braid.surface.acquireNextTexture()
        } catch (e: SurfaceException) {
            LOGGER.warn("Failed to acquire texture")
            braid.valid = false
            return
        }

        val color = target.colorTextureView ?: throw IllegalStateException("The braid target has no color texture")
        braid.surface.blitFromTexture(encoder, color)
        encoder.submit()
        braid.surface.present()
    }

    @JvmStatic fun glfwDestroyWindow(window: Long) {
        val braid = BRAID_SURFACES.remove(window)
        if (braid != null) braid.surface.close()
        GLFW.glfwDestroyWindow(window)
    }

    private object GlHolder {
        private val SET_IN_RENDER_PASS: MethodHandle

        init {
            try {
                val accessor = Class.forName("io.wispforest.owo.mixin.ui.access.GlCommandEncoderAccessor")
                SET_IN_RENDER_PASS = MethodHandles.lookup()
                    .findVirtual(accessor, "owo\$setInRenderPass", MethodType.methodType(Void.TYPE, Boolean::class.java))
                    .asType(MethodType.methodType(Void.TYPE, Any::class.java, Boolean::class.java))
            } catch (e: ReflectiveOperationException) {
                throw ExceptionInInitializerError(e)
            }
        }

        @JvmStatic fun set(backend: Any, inRenderPass: Boolean) {
            try {
                SET_IN_RENDER_PASS.invokeExact(backend, inRenderPass)
            } catch (t: Throwable) {
                throw IllegalStateException(t)
            }
        }
    }
}
