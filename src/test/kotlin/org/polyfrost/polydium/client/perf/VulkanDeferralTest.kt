package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.renderpearl.api.textures.GpuTexture
import org.joml.Vector4f
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import sun.misc.Unsafe
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanCommandEncoder
import org.polyfrost.polydium.vulkan.VulkanGpuTexture
*///?}

class VulkanDeferralTest {
    @Test
    fun `every command that reads or writes one texture clears it first`() {
        val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe
        val deferral = VulkanCommandEncoder::class.java.getDeclaredField("polydium\$deferral").apply { isAccessible = true }
        val names = setOf("writeToTexture", "copyBufferToTexture", "copyTextureToBuffer")
        val commands = VulkanCommandEncoder::class.java.methods.filter { it.name in names }
        assertTrue(commands.isNotEmpty())

        for (command in commands) {
            val texture = unsafe.allocateInstance(VulkanGpuTexture::class.java) as GpuTexture
            val cleared = ArrayList<Any?>()
            val host = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(VulkanDeferral.Host::class.java)) { _, method, args ->
                if (method.name == "polydium\$clearColorUnsynced") cleared += args[1]
                null
            } as VulkanDeferral.Host
            val encoder = unsafe.allocateInstance(VulkanCommandEncoder::class.java)
            deferral.set(encoder, VulkanDeferral(host).apply { deferColorClear(texture, Vector4f()) })
            val arguments = command.parameterTypes.map<Class<*>, Any?> {
                when (it) {
                    GpuTexture::class.java -> texture
                    Int::class.java -> 0
                    Long::class.java -> 0L
                    else -> null
                }
            }
            try {
                command.invoke(encoder, *arguments.toTypedArray())
            } catch (_: InvocationTargetException) {
                // the bare encoder fails right after the hook at its head
            }
            assertEquals(listOf<Any?>(texture), cleared, command.toString())
        }
    }
}
//?}
