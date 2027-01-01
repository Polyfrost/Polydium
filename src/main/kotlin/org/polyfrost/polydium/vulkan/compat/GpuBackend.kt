package org.polyfrost.polydium.vulkan.compat

//? if < 26.1 {
/*import com.mojang.renderpearl.api.pipeline.ShaderSource
import com.mojang.renderpearl.api.device.GpuDevice

interface GpuBackend {
  fun getName(): String

  fun setWindowHints()

  fun handleWindowCreationErrors(error: GLFWErrorCapture.Error)

  fun createDevice(window: Long, defaultShaderSource: ShaderSource, debugOptions: GpuDebugOptions): GpuDevice
}
*///?}
