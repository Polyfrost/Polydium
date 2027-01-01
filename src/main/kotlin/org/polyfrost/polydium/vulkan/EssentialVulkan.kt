package org.polyfrost.polydium.vulkan

import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.commands.GpuFence
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.renderpearl.api.textures.GpuTexture
import org.joml.Matrix4f
import org.joml.Vector4f
import org.lwjgl.BufferUtils
import org.spongepowered.asm.mixin.Mixins

import java.lang.reflect.Field
import java.lang.reflect.Method
import java.nio.ByteBuffer
import java.nio.FloatBuffer

object EssentialVulkan {

    @JvmStatic fun registerMixins() {
        if (EssentialVulkan::class.java.classLoader.getResource("gg/essential/universal/render/UGpuDeviceImpl.class") == null) return
        try {
            val processor = IrisVulkanGate.processor()
            Mixins.addConfiguration("mixins.polydium.late.json")
            val count = processor.javaClass.getDeclaredField("transformedCount")
            count.setAccessible(true)
            count.setInt(processor, 0)
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Cannot register Essential's Vulkan patches", e)
        }
    }

    private var copyAccess: CopyAccess? = null

    private class CopyAccess(type: Class<*>) {
        @JvmField val getUc: Method = Class.forName("gg.essential.util.image.GpuTexture", false, type.classLoader).getMethod("getUc")

        @JvmField val getMc: Method = Class.forName("gg.essential.universal.render.UGpuTextureImpl", false, type.classLoader).getMethod("getMc")

        @JvmField val getters: Array<Method> = arrayOf("getSrc", "getSrcX", "getSrcY", "getDestX", "getDestY", "getWidth", "getHeight").map { type.getMethod(it) }.toTypedArray()
    }

    @JvmStatic fun guiProjection(matrix: Matrix4f, buffer: ByteBuffer): ByteBuffer = (if (VulkanActive.active && VulkanActive.zZeroToOne()) Matrix4f().translate(0.0F, 0.0F, 0.5F).scale(1.0F, 1.0F, 0.5F).mul(matrix) else matrix).get(buffer)

    @JvmStatic fun isZZeroToOne(essential: Boolean): Boolean = if (VulkanActive.active) VulkanActive.zZeroToOne() else essential

    @JvmStatic fun clearColor(texture: GpuTexture, red: Byte, green: Byte, blue: Byte, alpha: Byte) {
        VulkanDevice.current().createCommandEncoder().clearColorTexture(texture, Vector4f((red.toInt() and 255).toFloat(), (green.toInt() and 255).toFloat(), (blue.toInt() and 255).toFloat(), (alpha.toInt() and 255).toFloat()).div(255.0F))
    }

    @JvmStatic fun clearDepth(texture: GpuTexture, depth: Float) {
        VulkanDevice.current().createCommandEncoder().clearDepthTexture(texture, depth.toDouble())
    }

    @JvmStatic fun copyFrom(destination: GpuTexture, sources: Iterable<Any>) {
        try {
            for (op in sources) {
                val access = copyAccess ?: CopyAccess(op.javaClass).also { copyAccess = it }
                val v = IntArray(7)
                for (i in 1 until 7) v[i] = access.getters[i].invoke(op) as Int
                val source = access.getMc.invoke(access.getUc.invoke(access.getters[0].invoke(op))) as GpuTexture
                VulkanDevice.current().createCommandEncoder().copyTextureToTexture(source, destination, 0, v[3], v[4], v[1], v[2], v[5], v[6])
            }
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Essential GpuTexture.CopyOp changed shape", e)
        }
    }

    @JvmStatic fun readPixelColors(texture: GpuTexture, x: Int, y: Int, width: Int, height: Int): ByteBuffer = read(texture, x, y, width, height, ByteBuffer.allocate(width * height * 4))

    @JvmStatic fun readPixelDepths(texture: GpuTexture, x: Int, y: Int, width: Int, height: Int): FloatBuffer = read(texture, x, y, width, height, BufferUtils.createByteBuffer(width * height * 4)).rewind().asFloatBuffer()

    @JvmStatic private fun read(texture: GpuTexture, x: Int, y: Int, width: Int, height: Int, out: ByteBuffer): ByteBuffer {
        val device = VulkanDevice.current()
        val buffer = device.createBuffer({ "Essential readPixels buffer" }, GpuBuffer.USAGE_MAP_READ or GpuBuffer.USAGE_COPY_DST, width.toLong() * height * 4)
        try {
            val encoder = device.createCommandEncoder()
            encoder.copyTextureToBuffer(texture, buffer, 0L, {
            }, 0, x, y, width, height)
            val fence = encoder.createFence()
            try {
                encoder.submit()
                fence.awaitCompletion(Long.MAX_VALUE)
            } finally {
                fence.close()
            }
            val view = encoder.mapBuffer(buffer.slice(), true, false)
            try {
                out.put(view.data())
            } finally {
                view.close()
            }
            return out
        } finally {
            buffer.close()
        }
    }

    @JvmStatic fun upload(texture: GpuTexture, pixels: ByteBuffer, width: Int, height: Int) {
        VulkanDevice.current().createCommandEncoder().writeToTexture(texture, pixels, NativeImage.Format.RGBA, 0, 0, 0, 0, width, height)
    }
}
