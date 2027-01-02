package org.polyfrost.polydium.vulkan.sodium

import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.blaze3d.buffers.Std140Builder
import net.minecraft.client.renderer.DynamicUniformStorage
import org.polyfrost.polydium.client.perf.uncheckedCast
import org.polyfrost.polydium.compat.Mods
import org.slf4j.LoggerFactory

import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.nio.ByteBuffer

object SssVulkan {
    const val UNIFORM = "SssSaturation"

    private class Handles(@JvmField val saturation: MethodHandle, @JvmField val thenFog: MethodHandle)

    private val HANDLES: Handles? = if (Mods.loaded("shadesaturationslider")) {
        try {
            val config = Class.forName("me.cortex.sss.client.Config", true, SssVulkan::class.java.classLoader)
            val lookup = MethodHandles.publicLookup()
            Handles(
                lookup.findStaticGetter(config, "SATURATION", Float::class.java),
                lookup.findStaticGetter(config, "SATURATION_THEN_FOG", Boolean::class.java)
            )
        } catch (e: ReflectiveOperationException) {
            LoggerFactory.getLogger("polydium/vulkan").warn("Shade & Saturation Slider config not found, terrain saturation is off", e)
            null
        }
    } else null

    @JvmField val LOADED = HANDLES != null

    private var storage: DynamicUniformStorage<Block>? = null

    @JvmStatic fun slice(): GpuBufferSlice {
        var uniforms = storage
        if (uniforms == null) {
            uniforms = DynamicUniformStorage("Shade & Saturation terrain uniforms", 16, 8)
            storage = uniforms
        }
        return uniforms.writeUniform(Block(multiplier()))
    }

    @JvmStatic fun endFrame() {
        storage?.endFrame()
    }

    @JvmStatic private fun multiplier(): Float {
        try {
            // read only when LOADED
            val handles = HANDLES.uncheckedCast<Handles>()
            val saturation = handles.saturation.invokeExact() as Float
            return if (handles.thenFog.invokeExact() as Boolean) -saturation else saturation
        } catch (t: Throwable) {
            throw IllegalStateException(t)
        }
    }

    @JvmRecord private data class Block(val multiplier: Float) : DynamicUniformStorage.DynamicUniform {
        override fun write(buffer: ByteBuffer) {
            Std140Builder.intoBuffer(buffer).putFloat(this.multiplier).get()
        }
    }
}
