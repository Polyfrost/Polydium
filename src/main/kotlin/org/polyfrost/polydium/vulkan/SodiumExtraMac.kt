package org.polyfrost.polydium.vulkan

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import org.lwjgl.glfw.GLFW

object SodiumExtraMac {
    private val IS_ENABLED: MethodHandle?

    @JvmField var window = 0L

    init {
        var handle: MethodHandle? = null
        try {
            handle = MethodHandles.publicLookup().findStatic(
                Class.forName("me.flashyreese.mods.sodiumextra.client.util.MacReducedResolution"), "isEnabled", MethodType.methodType(Boolean::class.java)
            )
        } catch (ignored: ReflectiveOperationException) {
            // the other mod changed shape; leave its integration off
        } catch (ignored: LinkageError) {
            // the other mod changed shape; leave its integration off
        }
        IS_ENABLED = handle
    }

    @JvmStatic fun enabled(): Boolean {
        try {
            return IS_ENABLED != null && (IS_ENABLED.invokeExact() as Boolean)
        } catch (ignored: Throwable) {
            return false
        }
    }

    @JvmStatic fun reduceSwapchain(window: Long, width: IntArray, height: IntArray) {
        val windowWidth = IntArray(1)
        val windowHeight = IntArray(1)
        GLFW.glfwGetWindowSize(window, windowWidth, windowHeight)
        if (isHighDpi(width[0], height[0], windowWidth[0], windowHeight[0]) && enabled()) {
            width[0] = Math.max(1, width[0] / 2)
            height[0] = Math.max(1, height[0] / 2)
        }
    }

    @JvmStatic fun isHighDpi(window: Long): Boolean {
        val framebufferWidth = IntArray(1)
        val framebufferHeight = IntArray(1)
        val windowWidth = IntArray(1)
        val windowHeight = IntArray(1)
        GLFW.glfwGetFramebufferSize(window, framebufferWidth, framebufferHeight)
        GLFW.glfwGetWindowSize(window, windowWidth, windowHeight)
        return isHighDpi(framebufferWidth[0], framebufferHeight[0], windowWidth[0], windowHeight[0])
    }

    @JvmStatic fun isHighDpi(framebufferWidth: Int, framebufferHeight: Int, windowWidth: Int, windowHeight: Int): Boolean = windowWidth > 0 && windowHeight > 0 && (framebufferWidth > windowWidth || framebufferHeight > windowHeight)
}
