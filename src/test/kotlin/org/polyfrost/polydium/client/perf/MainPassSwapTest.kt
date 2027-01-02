package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.frontend.FrontendCommandEncoder
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import sun.misc.Unsafe
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy

class MainPassSwapTest {
    private class Pass {
        var closes = 0
        val proxy = Proxy.newProxyInstance(RenderPass::class.java.classLoader, arrayOf(RenderPass::class.java)) { self, method, args ->
            when (method.name) {
                "close" -> {
                    closes++
                    null
                }

                "hashCode" -> System.identityHashCode(self)

                "equals" -> self === args[0]

                "toString" -> "Pass"

                else -> null
            }
        } as RenderPass
    }

    @AfterEach
    fun clear() {
        MainPassSwap.take()
        MainPassSwap.reclaim(Pass().proxy)
    }

    @Test
    fun `a pass handed back after the swap is reclaimed`() {
        val foreign = Pass()
        val reopened = Pass()
        MainPassSwap.reopened(foreign.proxy, reopened.proxy)
        assertSame(reopened.proxy, MainPassSwap.take())
        assertSame(reopened.proxy, MainPassSwap.reclaim(foreign.proxy))
    }

    @Test
    fun `the first replaced pass is kept across chained swaps`() {
        val foreign = Pass()
        val first = Pass()
        val second = Pass()
        MainPassSwap.reopened(foreign.proxy, first.proxy)
        MainPassSwap.reopened(first.proxy, second.proxy)
        assertEquals(1, first.closes)
        assertSame(second.proxy, MainPassSwap.take())
        assertSame(second.proxy, MainPassSwap.reclaim(foreign.proxy))
    }

    @Test
    fun `an unrelated pass is left alone`() {
        val foreign = Pass()
        val reopened = Pass()
        val other = Pass()
        MainPassSwap.reopened(foreign.proxy, reopened.proxy)
        MainPassSwap.take()
        assertSame(other.proxy, MainPassSwap.reclaim(other.proxy))
    }

    @Test
    fun `reclaiming forgets the swap`() {
        val foreign = Pass()
        val reopened = Pass()
        MainPassSwap.reopened(foreign.proxy, reopened.proxy)
        MainPassSwap.take()
        MainPassSwap.reclaim(reopened.proxy)
        assertSame(foreign.proxy, MainPassSwap.reclaim(foreign.proxy))
        assertNull(MainPassSwap.take())
    }

    @Test
    fun `the pass closed at the end of the frame is the reclaimed one`() {
        val foreign = Pass()
        val reopened = Pass()
        MainPassSwap.reopened(foreign.proxy, reopened.proxy)
        MainPassSwap.take()
        val drawn = MainPassSwap.reclaim(foreign.proxy)
        assertSame(reopened.proxy, MainPassSwap.reclaim(drawn))
    }

    @Test
    fun `a frame without classic transparency still closes the reopened pass`() {
        val foreign = Pass()
        val reopened = Pass()
        MainPassSwap.reopened(foreign.proxy, reopened.proxy)
        MainPassSwap.take()
        assertSame(reopened.proxy, MainPassSwap.reclaim(foreign.proxy))
        assertNull(MainPassSwap.take())
    }

    @Test
    fun `every encoder command that needs the pass closed suspends the reopened one`() {
        val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe
        val target = unsafe.allocateInstance(TextureTarget::class.java) as RenderTarget
        val encoder = unsafe.allocateInstance(FrontendCommandEncoder::class.java)
        val real = ReopenedMainPass::class.java.getDeclaredField("real").apply { isAccessible = true }
        val commands = FrontendCommandEncoder::class.java.methods.filter { Regex("(clear|copy|writeTo).*|createFence").matches(it.name) }
        assertTrue(commands.isNotEmpty())

        for (command in commands) {
            val open = Pass()
            real.set(MainPassSwap.reopen(Pass().proxy, target, null), open.proxy)
            val arguments = command.parameterTypes.map<Class<*>, Any?> {
                when (it) {
                    Int::class.java -> 0
                    Long::class.java -> 0L
                    Double::class.java -> 0.0
                    Byte::class.java -> 0.toByte()
                    else -> null
                }
            }
            try {
                command.invoke(encoder, *arguments.toTypedArray())
            } catch (_: InvocationTargetException) {
                // the bare encoder fails right after the hook at its head
            }
            assertEquals(1, open.closes, command.toString())
        }
    }
}
//?}
