package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 && < 26.3 {
/*import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import sun.misc.Unsafe
import java.lang.reflect.InvocationTargetException
import java.util.OptionalDouble
import java.util.OptionalInt

class GlDrawSetupDedupTest {
    @Test
    fun `every new render pass forgets the scissor box of the last one`() {
        val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe
        val encoderClass = Class.forName("com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
        val scissorSet = encoderClass.getDeclaredField("polydium\$scissorSet").apply { isAccessible = true }

        for (create in encoderClass.declaredMethods.filter { it.name == "createRenderPass" && !it.isBridge }) {
            val encoder = unsafe.allocateInstance(encoderClass)
            scissorSet.setBoolean(encoder, true)
            val arguments = create.parameterTypes.map<Class<*>, Any?> {
                when (it) {
                    OptionalInt::class.java -> OptionalInt.empty()
                    OptionalDouble::class.java -> OptionalDouble.empty()
                    else -> null
                }
            }
            create.isAccessible = true
            try {
                create.invoke(encoder, *arguments.toTypedArray())
            } catch (_: InvocationTargetException) {
                // the bare encoder fails right after the hook at its head
            }
            assertFalse(scissorSet.getBoolean(encoder), create.toString())
        }
    }
}
*///?}
