package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VkCommandBuffer

import java.lang.foreign.FunctionDescriptor
import java.lang.foreign.Linker
import java.lang.foreign.MemorySegment
import java.lang.foreign.ValueLayout
import java.lang.invoke.MethodHandle
import java.nio.ByteBuffer

object PushConstantCall {
    private val CALL: MethodHandle? = link()

    @Volatile private var failed = false
    private var function: MemorySegment? = null

    @JvmStatic private fun link(): MethodHandle? {
        try {
            if (ValueLayout.ADDRESS.byteSize() != java.lang.Long.BYTES.toLong()) {
                return null
            }
            return Linker.nativeLinker().downcallHandle(FunctionDescriptor.ofVoid(ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG,
                ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG))
        } catch (throwable: Throwable) {
            return null
        }
    }

    @JvmStatic fun push(commandBuffer: VkCommandBuffer, layout: Long, stageFlags: Int, offset: Int, values: ByteBuffer): Boolean {
        if (CALL == null || failed) {
            return false
        }
        val address = commandBuffer.capabilities.vkCmdPushConstants
        if (address == 0L) {
            return false
        }
        var target: MemorySegment? = function
        if (target == null || target.address() != address) {
            target = MemorySegment.ofAddress(address)
            function = target
        }
        try {
            CALL.invokeExact(target, commandBuffer.address(), layout, stageFlags, offset, values.remaining(), MemoryUtil.memAddress(values))
            return true
        } catch (throwable: Throwable) {
            failed = true
            return false
        }
    }
}
//?}
