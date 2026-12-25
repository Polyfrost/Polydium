package org.polyfrost.polydium.vulkan

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import org.lwjgl.PointerBuffer
import org.lwjgl.system.Platform
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkAllocationCallbacks
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkDeviceCreateInfo
import org.lwjgl.vulkan.VkPhysicalDevice
import org.polyfrost.polydium.client.perf.uncheckedCast
import org.polyfrost.polydium.compat.Mods
import org.slf4j.Logger
import org.slf4j.LoggerFactory

/**
 * Optional bridge to Slipstream's macOS IOSurface presenter (`dev.rdh.slipstream.VulkanPresenter`).
 *
 * On macOS, presenting through MoltenVK's swapchain makes every frame's submission wait for a
 * `CAMetalLayer` drawable, so the render thread ends up blocked in `awaitSubmitCompletion`
 * for most of the frame. Slipstream renders into IOSurfaces imported with `VK_EXT_metal_objects`
 * and hands the newest finished one to the window's layer without blocking, which removes that stall.
 *
 * Slipstream hooks Mojang's own Vulkan backend on 26.x, but on the 1.21.11/26.1 backport the
 * backend lives in this package, so Polydium wires the presenter in itself. Everything is reflective so
 * Slipstream stays an optional runtime companion. Disable with `-Dpolydium.slipstreamPresent=false`.
 */
object SlipstreamMac {
    private val LOGGER = LoggerFactory.getLogger("polydium/slipstream")
    private val CREATE_DEVICE: MethodHandle?
    private val CREATE: MethodHandle?

    // Presenter uses the rest, and only exists when CREATE was found with them
    @JvmField internal val ACQUIRE: MethodHandle?

    @JvmField internal val IMAGE: MethodHandle?

    @JvmField internal val SEMAPHORE: MethodHandle?

    @JvmField internal val SUBMITTED: MethodHandle?

    @JvmField internal val PRESENT: MethodHandle?

    @JvmField internal val CLOSE: MethodHandle?

    init {
        var createDevice: MethodHandle? = null
        var create: MethodHandle? = null
        var acquire: MethodHandle? = null
        var image: MethodHandle? = null
        var semaphore: MethodHandle? = null
        var submitted: MethodHandle? = null
        var present: MethodHandle? = null
        var close: MethodHandle? = null
        if (Platform.get() == Platform.MACOSX && Mods.loaded("slipstream") && "false" != System.getProperty("polydium.slipstreamPresent")) {
            try {
                val presenter = Class.forName("dev.rdh.slipstream.VulkanPresenter")
                val lookup = MethodHandles.publicLookup()
                createDevice = lookup.findStatic(presenter, "createDevice",
                    MethodType.methodType(Int::class.java, VkPhysicalDevice::class.java, VkDeviceCreateInfo::class.java, VkAllocationCallbacks::class.java, PointerBuffer::class.java))
                create = lookup.findStatic(presenter, "create",
                    MethodType.methodType(presenter, VkDevice::class.java, Long::class.java, Boolean::class.java, Int::class.java, Int::class.java, Int::class.java))
                acquire = instance(lookup, presenter, "acquire", Boolean::class.java)
                image = instance(lookup, presenter, "image", Long::class.java)
                semaphore = instance(lookup, presenter, "semaphore", Long::class.java)
                submitted = instance(lookup, presenter, "submitted", Long::class.java)
                present = instance(lookup, presenter, "present", Void.TYPE)
                close = instance(lookup, presenter, "close", Void.TYPE)
                create = create.asType(MethodType.methodType(Any::class.java, VkDevice::class.java, Long::class.java, Boolean::class.java, Int::class.java, Int::class.java, Int::class.java))
            } catch (e: ReflectiveOperationException) {
                LOGGER.warn("Slipstream is loaded but its Vulkan presenter API is unavailable; keeping the MoltenVK swapchain", e)
                createDevice = null
                create = null
            } catch (e: LinkageError) {
                LOGGER.warn("Slipstream is loaded but its Vulkan presenter API is unavailable; keeping the MoltenVK swapchain", e)
                createDevice = null
                create = null
            }
        }
        CREATE_DEVICE = createDevice
        CREATE = create
        ACQUIRE = acquire
        IMAGE = image
        SEMAPHORE = semaphore
        SUBMITTED = submitted
        PRESENT = present
        CLOSE = close
    }

    @JvmStatic private fun instance(lookup: MethodHandles.Lookup, owner: Class<*>, name: String, returnType: Class<*>): MethodHandle = lookup.findVirtual(owner, name, MethodType.methodType(returnType)).asType(MethodType.methodType(returnType, Any::class.java))

    @JvmStatic fun available(): Boolean = CREATE != null

    /**
     * `vkCreateDevice`, additionally enabling `VK_EXT_metal_objects` when Slipstream can present with it.
     */
    @JvmStatic fun createDevice(physical: VkPhysicalDevice, info: VkDeviceCreateInfo, result: PointerBuffer): Int {
        if (CREATE_DEVICE != null) {
            try {
                return CREATE_DEVICE.invokeExact(physical, info, null as VkAllocationCallbacks?, result) as Int
            } catch (t: Throwable) {
                LOGGER.warn("Slipstream device creation failed; creating the device without it", t)
            }
        }

        return VK12.vkCreateDevice(physical, info, null, result)
    }

    /**
     * Creates a presenter for the window, or returns null if Slipstream can't present to it.
     */
    @JvmStatic fun create(device: VkDevice, window: Long, width: Int, height: Int, format: Int): Presenter? {
        if (CREATE == null) {
            return null
        }

        try {
            val handle = CREATE.invokeExact(device, window, false, width, height, format)
            if (handle == null) {
                return null
            }

            LOGGER.info("Presenting Vulkan through Slipstream IOSurfaces ({}x{}); MoltenVK swapchain acquire/present bypassed", width, height)
            return Presenter(handle)
        } catch (t: Throwable) {
            LOGGER.warn("Slipstream presenter initialization failed; keeping the MoltenVK swapchain", t)
            return null
        }
    }

    @JvmStatic internal fun rethrow(t: Throwable): RuntimeException {
        if (t is RuntimeException) {
            return t
        }
        if (t is Error) {
            throw t
        }
        return IllegalStateException(t)
    }

    class Presenter(private val handle: Any) {
        /**
         * Shows any finished frame, then reserves a free IOSurface. Returns false if none is free yet.
         */
        fun acquire(): Boolean {
            try {
                return ACQUIRE.uncheckedCast<MethodHandle>().invokeExact(this.handle) as Boolean
            } catch (t: Throwable) {
                throw rethrow(t)
            }
        }

        fun image(): Long {
            try {
                return IMAGE.uncheckedCast<MethodHandle>().invokeExact(this.handle) as Long
            } catch (t: Throwable) {
                throw rethrow(t)
            }
        }

        fun semaphore(): Long {
            try {
                return SEMAPHORE.uncheckedCast<MethodHandle>().invokeExact(this.handle) as Long
            } catch (t: Throwable) {
                throw rethrow(t)
            }
        }

        /**
         * Timeline value the blit submission must signal for the reserved IOSurface.
         */
        fun submitted(): Long {
            try {
                return SUBMITTED.uncheckedCast<MethodHandle>().invokeExact(this.handle) as Long
            } catch (t: Throwable) {
                throw rethrow(t)
            }
        }

        /**
         * Non-blocking: hands the newest completed IOSurface to the window's layer.
         */
        fun present() {
            try {
                PRESENT.uncheckedCast<MethodHandle>().invokeExact(this.handle)
            } catch (t: Throwable) {
                throw rethrow(t)
            }
        }

        fun close() {
            try {
                CLOSE.uncheckedCast<MethodHandle>().invokeExact(this.handle)
            } catch (t: Throwable) {
                throw rethrow(t)
            }
        }
    }
}
