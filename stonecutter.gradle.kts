plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.4-fabric"

stonecutter handlers {
    inherit("json5", "json")
    inherit("fsh", "glsl")
    inherit("fsh", "frag")
    inherit("fsh", "comp")
}

val renderpearl264Moves = mapOf(
    "renderpearl.backend.api.SpvModule" to "renderpearl.api.pipeline.SpvModule",
    "blaze3d.systems.ScissorState" to "renderpearl.util.ScissorState",
)

val renderpearlRevertedIn264 = setOf(
    "renderpearl.api.pipeline.RenderPipeline",
    "renderpearl.api.vertex.VertexFormat",
    "renderpearl.api.vertex.VertexFormatElement",
)

val renderpearlRenames = mapOf(
    "renderpearl.api.GpuFormat" to "blaze3d.GpuFormat",
    "renderpearl.api.pipeline.BindGroupLayout" to "blaze3d.pipeline.BindGroupLayout",
    "renderpearl.api.buffers.GpuBuffer" to "blaze3d.buffers.GpuBuffer",
    "renderpearl.api.buffers.GpuBufferSlice" to "blaze3d.buffers.GpuBufferSlice",
    "renderpearl.api.commands.CommandEncoder" to "blaze3d.systems.CommandEncoder",
    "renderpearl.api.device.BackendCreationException" to "blaze3d.systems.BackendCreationException",
    "renderpearl.api.commands.GpuFence" to "blaze3d.buffers.GpuFence",
    "renderpearl.api.commands.RenderPass" to "blaze3d.systems.RenderPass",
    "renderpearl.api.commands.RenderPassDescriptor" to "blaze3d.systems.RenderPassDescriptor",
    "renderpearl.api.device.GpuDevice" to "blaze3d.systems.GpuDevice",
    "renderpearl.api.device.GpuSurface" to "blaze3d.systems.GpuSurface",
    "renderpearl.api.device.SurfaceException" to "blaze3d.systems.SurfaceException",
    "renderpearl.api.pipeline.BlendFunction" to "blaze3d.pipeline.BlendFunction",
    "renderpearl.api.pipeline.ColorTargetState" to "blaze3d.pipeline.ColorTargetState",
    "renderpearl.api.pipeline.CompareOp" to "blaze3d.platform.CompareOp",
    "renderpearl.api.pipeline.CompiledRenderPipeline" to "blaze3d.pipeline.CompiledRenderPipeline",
    "renderpearl.api.pipeline.DepthStencilState" to "blaze3d.pipeline.DepthStencilState",
    "renderpearl.api.pipeline.IndexType" to "blaze3d.IndexType",
    "renderpearl.api.pipeline.PrimitiveTopology" to "blaze3d.PrimitiveTopology",
    "renderpearl.api.pipeline.RenderPipeline" to "blaze3d.pipeline.RenderPipeline",
    "renderpearl.api.pipeline.ShaderSource" to "blaze3d.shaders.ShaderSource",
    "renderpearl.api.pipeline.ShaderType" to "blaze3d.shaders.ShaderType",
    "renderpearl.api.textures.FilterMode" to "blaze3d.textures.FilterMode",
    "renderpearl.api.textures.GpuSampler" to "blaze3d.textures.GpuSampler",
    "renderpearl.api.textures.GpuTexture" to "blaze3d.textures.GpuTexture",
    "renderpearl.api.textures.GpuTextureView" to "blaze3d.textures.GpuTextureView",
    "renderpearl.api.vertex.VertexFormat" to "blaze3d.vertex.VertexFormat",
    "renderpearl.api.vertex.VertexFormatElement" to "blaze3d.vertex.VertexFormatElement",
    "renderpearl.backend.api.GpuDeviceBackend" to "blaze3d.systems.GpuDeviceBackend",
    "renderpearl.backend.api.RenderPassBackend" to "blaze3d.systems.RenderPassBackend",
    "renderpearl.backend.opengl.DirectStateAccess" to "blaze3d.opengl.DirectStateAccess",
    "renderpearl.backend.opengl.GlConst" to "blaze3d.opengl.GlConst",
    "renderpearl.backend.opengl.GlProgram" to "blaze3d.opengl.GlProgram",
    "renderpearl.backend.opengl.GlSampler" to "blaze3d.opengl.GlSampler",
    "renderpearl.backend.opengl.GlTexture" to "blaze3d.opengl.GlTexture",
    "renderpearl.backend.opengl.Uniform" to "blaze3d.opengl.Uniform",
    "renderpearl.backend.opengl.GlStateManager" to "blaze3d.opengl.GlStateManager",
    "renderpearl.backend.opengl.GlCommandEncoder" to "blaze3d.opengl.GlCommandEncoder",
    "renderpearl.backend.opengl.GlDevice" to "blaze3d.opengl.GlDevice",
    "renderpearl.backend.opengl.GlBuffer" to "blaze3d.opengl.GlBuffer",
    "renderpearl.backend.opengl.GlFence" to "blaze3d.opengl.GlFence",
    "renderpearl.backend.opengl.GlSurface" to "blaze3d.opengl.GlSurface",
    "renderpearl.backend.opengl.GlRenderPass" to "blaze3d.opengl.GlRenderPass",
    "renderpearl.backend.opengl.GlRenderPipeline" to "blaze3d.opengl.GlRenderPipeline",
    "renderpearl.backend.opengl.GlStateManager" to "blaze3d.opengl.GlStateManager",
    "renderpearl.backend.vulkan.Destroyable" to "blaze3d.vulkan.Destroyable",
    "renderpearl.backend.vulkan.DestructionQueue" to "blaze3d.vulkan.DestructionQueue",
    "renderpearl.api.device.DeviceType" to "blaze3d.systems.DeviceType",
    "renderpearl.api.device.GpuBackend" to "blaze3d.systems.GpuBackend",
    "renderpearl.backend.vulkan.VulkanBackend" to "blaze3d.vulkan.VulkanBackend",
    "renderpearl.backend.vulkan.VulkanPhysicalDevice" to "blaze3d.vulkan.VulkanPhysicalDevice",
    "renderpearl.backend.util.TransientBlockAllocator" to "blaze3d.util.TransientBlockAllocator",
    "renderpearl.backend.vulkan.VulkanCommandEncoder" to "blaze3d.vulkan.VulkanCommandEncoder",
    "renderpearl.backend.vulkan.VulkanConst" to "blaze3d.vulkan.VulkanConst",
    "renderpearl.backend.vulkan.VulkanDebug" to "blaze3d.vulkan.VulkanDebug",
    "renderpearl.backend.vulkan.VulkanDevice" to "blaze3d.vulkan.VulkanDevice",
    "renderpearl.backend.vulkan.VulkanGpuBuffer" to "blaze3d.vulkan.VulkanGpuBuffer",
    "renderpearl.backend.vulkan.VulkanGpuSurface" to "blaze3d.vulkan.VulkanGpuSurface",
    "renderpearl.backend.vulkan.VulkanGpuTexture" to "blaze3d.vulkan.VulkanGpuTexture",
    "renderpearl.backend.vulkan.VulkanGpuTextureView" to "blaze3d.vulkan.VulkanGpuTextureView",
    "renderpearl.backend.vulkan.VulkanGpuSampler" to "blaze3d.vulkan.VulkanGpuSampler",
    "renderpearl.backend.vulkan.init.VulkanFeature" to "blaze3d.vulkan.init.VulkanFeature",
    "renderpearl.backend.vulkan.init.VulkanPNextStruct" to "blaze3d.vulkan.init.VulkanPNextStruct",
    "renderpearl.api.buffers.TransientMemory" to "blaze3d.systems.TransientMemory",
    "renderpearl.backend.vulkan.VulkanInstance" to "blaze3d.vulkan.VulkanInstance",
    "renderpearl.backend.vulkan.VulkanQueue" to "blaze3d.vulkan.VulkanQueue",
    "renderpearl.backend.vulkan.VulkanQueryPool" to "blaze3d.vulkan.VulkanQueryPool",
    "renderpearl.backend.vulkan.VulkanRenderPass" to "blaze3d.vulkan.VulkanRenderPass",
    "renderpearl.backend.vulkan.VulkanRenderPipeline" to "blaze3d.vulkan.VulkanRenderPipeline",
    "renderpearl.backend.vulkan.VulkanTransientMemory" to "blaze3d.vulkan.VulkanTransientMemory",
    "renderpearl.backend.vulkan.VulkanUtils" to "blaze3d.vulkan.VulkanUtils",
    "renderpearl.backend.vulkan.checkpoints.CheckpointExtension" to "blaze3d.vulkan.checkpoints.CheckpointExtension",
    "renderpearl.frontend.shaders.GlslCompiler" to "blaze3d.vulkan.glsl.GlslCompiler",
    "renderpearl.util.ShaderCompileException" to "blaze3d.vulkan.glsl.ShaderCompileException",
)

stonecutter parameters {
    replacements {
        string(eval(current.version, ">= 1.21.11"), "identifier") {
            replace("ResourceLocation", "Identifier")
        }
        string(eval(current.version, ">= 26.1")) {
            replace("accessWidener v2 named", "accessWidener v2 official")
        }
        string(eval(current.version, "< 26.1")) {
            for (name in listOf(
                "GLFWErrorCapture", "pipeline.ColorTargetState", "pipeline.DepthStencilState", "platform.CompareOp",
                "shaders.GpuDebugOptions", "systems.BackendCreationException", "systems.CommandEncoderBackend",
                "systems.GpuBackend", "systems.GpuDeviceBackend", "systems.RenderPassBackend",
            )) replace("com.mojang.blaze3d.$name", "org.polyfrost.polydium.vulkan.compat.${name.substringAfterLast('.')}")
        }
        string(eval(current.version, ">= 26.4")) {
            replace("net.minecraft.client.renderer.RenderPipelines", "net.minecraft.client.renderer.pipeline.RenderPipelines")
            replace("net/minecraft/client/renderer/RenderPipelines", "net/minecraft/client/renderer/pipeline/RenderPipelines")
            for ((old, new) in renderpearl264Moves) {
                replace("com.mojang.$old", "com.mojang.$new")
                replace("com/mojang/${old.replace('.', '/')}", "com/mojang/${new.replace('.', '/')}")
            }
        }
        string(eval(current.version, "< 26.3") || eval(current.version, ">= 26.4")) {
            for ((new, old) in renderpearlRenames.filterKeys { it in renderpearlRevertedIn264 }) {
                replace("com.mojang.$new", "com.mojang.$old")
                replace("com/mojang/${new.replace('.', '/')}", "com/mojang/${old.replace('.', '/')}")
            }
        }
        string(eval(current.version, "< 26.3")) {
            for ((new, old) in renderpearlRenames.filterKeys { it !in renderpearlRevertedIn264 }) {
                replace("com.mojang.$new", "com.mojang.$old")
                replace("com/mojang/${new.replace('.', '/')}", "com/mojang/${old.replace('.', '/')}")
            }
        }
    }
}

stonecutter tasks {
    order("runClient")
    order("publishModrinth")
}
