package org.polyfrost.polydium.vulkan

import com.mojang.logging.LogUtils
import java.lang.StackWalker.Option
import java.nio.ByteBuffer
import java.nio.LongBuffer
import java.util.function.Supplier
import java.util.stream.Collectors
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.EXTDebugUtils
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDebugUtilsLabelEXT
import org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackDataEXT
import org.lwjgl.vulkan.VkDebugUtilsMessengerCreateInfoEXT
import org.lwjgl.vulkan.VkDebugUtilsObjectNameInfoEXT
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkInstance
import org.lwjgl.vulkan.VkInstanceCreateInfo
import org.slf4j.Logger

interface VulkanDebug {
    fun chainCreateInfo(instanceCreateInfo: VkInstanceCreateInfo, stack: MemoryStack)

    fun setup(vkInstance: VkInstance)

    fun setObjectName(device: VkDevice, objectType: Int, objectHandle: Long, label: String)

    fun setObjectName(device: VkDevice, objectType: Int, objectHandle: Long, label: Supplier<String>)

    fun beginDebugGroup(buffer: VkCommandBuffer, label: Supplier<String>)

    fun endDebugGroup(buffer: VkCommandBuffer)

    fun destroy(instance: VkInstance)

    fun enabled(): Boolean

    class Disabled : VulkanDebug {
        override fun chainCreateInfo(instanceCreateInfo: VkInstanceCreateInfo, stack: MemoryStack) {
        }

        override fun setup(vkInstance: VkInstance) {
        }

        override fun setObjectName(device: VkDevice, objectType: Int, objectHandle: Long, label: String) {
        }

        override fun setObjectName(device: VkDevice, objectType: Int, objectHandle: Long, label: Supplier<String>) {
        }

        override fun beginDebugGroup(buffer: VkCommandBuffer, label: Supplier<String>) {
        }

        override fun endDebugGroup(buffer: VkCommandBuffer) {
        }

        override fun destroy(instance: VkInstance) {
        }

        override fun enabled(): Boolean = false
    }

    @Suppress("CAN_BE_VAL") // the compiler misses writes that follow in the same init block
    class Enabled(verbosity: Int, private val wantsDebugLabels: Boolean) : VulkanDebug {
        private var messenger = 0L
        private val severityBitmask: Int

        init {
            var severityBitmask = 0
            if (verbosity > 0) {
                for (i in 0 until Math.min(verbosity, DEBUG_LEVELS.size)) {
                    severityBitmask = severityBitmask or DEBUG_LEVELS[i]
                }
            }

            this.severityBitmask = severityBitmask
        }

        override fun chainCreateInfo(instanceCreateInfo: VkInstanceCreateInfo, stack: MemoryStack) {
            if (this.severityBitmask > 0) {
                instanceCreateInfo.pNext(
                    VkDebugUtilsMessengerCreateInfoEXT.calloc(stack)
                        .`sType$Default`()
                        .messageSeverity(this.severityBitmask)
                        .messageType(7)
                        .pfnUserCallback(this::onDebugMessage)
                )
            }
        }

        override fun setup(vkInstance: VkInstance) {
            val stack = MemoryStack.stackPush()

            try {
                val pointer = stack.callocLong(1)
                val createInfo = VkDebugUtilsMessengerCreateInfoEXT.calloc(stack)
                    .`sType$Default`()
                    .messageSeverity(this.severityBitmask)
                    .messageType(7)
                    .pfnUserCallback(this::onDebugMessage)
                val result = EXTDebugUtils.vkCreateDebugUtilsMessengerEXT(vkInstance, createInfo, null, pointer)
                if (result != 0) {
                    LOGGER.error("Error creating debug utils messenger: {}", VulkanUtils.resultToString(result))
                } else {
                    this.messenger = pointer.get(0)
                }
            } finally {
                stack.close()
            }
        }

        override fun setObjectName(device: VkDevice, objectType: Int, objectHandle: Long, label: String) {
            if (this.wantsDebugLabels) {
                val stack = MemoryStack.stackPush()

                try {
                    val name = stack.UTF8(label)
                    val nameInfo = VkDebugUtilsObjectNameInfoEXT.calloc(stack)
                        .`sType$Default`()
                        .pObjectName(name)
                        .objectType(objectType)
                        .objectHandle(objectHandle)
                    EXTDebugUtils.vkSetDebugUtilsObjectNameEXT(device, nameInfo)
                } finally {
                    stack.close()
                }
            }
        }

        override fun setObjectName(device: VkDevice, objectType: Int, objectHandle: Long, label: Supplier<String>) {
            if (this.wantsDebugLabels) {
                this.setObjectName(device, objectType, objectHandle, label.get())
            }
        }

        private fun onDebugMessage(messageSeverity: Int, messageTypes: Int, pCallbackData: Long, pUserData: Long): Int {
            val callbackData = VkDebugUtilsMessengerCallbackDataEXT.create(pCallbackData)
            val message = callbackData.pMessageString()
            if ((messageSeverity and 16) != 0) {
                LOGGER.info("{}", message)
            } else if ((messageSeverity and 256) != 0) {
                LOGGER.warn("{}", message)
            } else {
                if ((messageSeverity and 4096) != 0) {
                    if (message == null || !message.contains("vkDestroyInstance") && !message.contains("vkDestroyDevice")) {
                        val callStack = STACK_WALKER.walk { s -> s.filter { frame -> frame.declaringClass !== Enabled::class.java && !frame.declaringClass.packageName.startsWith("org.lwjgl") }
                            .limit(5L)
                            .map { frame -> "\t$frame" }
                            .collect(Collectors.joining("\n")) }
                        LOGGER.error("{}\n{}", message, callStack)
                    } else {
                        LOGGER.error("{}", message)
                    }

                    return 1
                }

                LOGGER.debug("{}", message)
            }

            return 0
        }

        override fun beginDebugGroup(buffer: VkCommandBuffer, label: Supplier<String>) {
            if (this.wantsDebugLabels) {
                val stack = MemoryStack.stackPush()

                try {
                    val name = stack.UTF8(label.get())
                    val nameInfo = VkDebugUtilsLabelEXT.calloc(stack).`sType$Default`().pLabelName(name)
                    EXTDebugUtils.vkCmdBeginDebugUtilsLabelEXT(buffer, nameInfo)
                } finally {
                    stack.close()
                }
            }
        }

        override fun endDebugGroup(buffer: VkCommandBuffer) {
            if (this.wantsDebugLabels) {
                EXTDebugUtils.vkCmdEndDebugUtilsLabelEXT(buffer)
            }
        }

        override fun destroy(instance: VkInstance) {
            if (this.messenger != 0L) {
                EXTDebugUtils.vkDestroyDebugUtilsMessengerEXT(instance, this.messenger, null)
            }
        }

        override fun enabled(): Boolean = true

        companion object {
            private val STACK_WALKER = StackWalker.getInstance(setOf(Option.RETAIN_CLASS_REFERENCE), 3)
            private val LOGGER = LogUtils.getLogger()
            const val MESSAGE_TYPE_BITMASK = 7
            private val DEBUG_LEVELS = intArrayOf(4096, 256, 16, 1)
        }
    }

    companion object {
        @JvmStatic fun create(verbosity: Int, wantsDebugLabels: Boolean, availableExtensions: Set<String>, enabledExtensions: MutableSet<String>): VulkanDebug {
            if ((verbosity > 0 || wantsDebugLabels) && availableExtensions.contains("VK_EXT_debug_utils")) {
                enabledExtensions.add("VK_EXT_debug_utils")
                return Enabled(verbosity, wantsDebugLabels)
            } else {
                return Disabled()
            }
        }
    }
}
