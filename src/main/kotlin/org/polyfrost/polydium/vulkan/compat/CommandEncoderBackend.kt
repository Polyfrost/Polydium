package org.polyfrost.polydium.vulkan.compat

//? if < 26.1 {
/*import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.blaze3d.platform.NativeImage
import com.mojang.renderpearl.api.commands.CommandEncoder
import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import java.util.OptionalDouble
import java.util.OptionalInt
import java.util.function.Supplier

interface CommandEncoderBackend : CommandEncoder {
  override fun createRenderPass(label: Supplier<String>, colorTexture: GpuTextureView, clearColor: OptionalInt): RenderPassBackend

  override fun createRenderPass(
    label: Supplier<String>, colorTexture: GpuTextureView, clearColor: OptionalInt, depthTexture: GpuTextureView?, clearDepth: OptionalDouble
  ): RenderPassBackend

  fun isInRenderPass(): Boolean

  override fun mapBuffer(buffer: GpuBuffer, read: Boolean, write: Boolean): GpuBuffer.MappedView = this.mapBuffer(buffer.slice(), read, write)

  override fun writeToTexture(destination: GpuTexture, source: NativeImage) {
    this.writeToTexture(destination, source, 0, 0, 0, 0, destination.getWidth(0), destination.getHeight(0), 0, 0)
  }
}
*///?}
