package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.spongepowered.asm.mixin.Mixin;

/**
 * Lets the mixin plugin redirect LWJGL's OpenGL bindings with GlRedirect. Extensions are here when a mod on Modrinth uses them.
 */
@Mixin(targets = {
        "org.lwjgl.opengl.GL",
        "org.lwjgl.opengl.GL11", "org.lwjgl.opengl.GL11C", "org.lwjgl.opengl.GL12", "org.lwjgl.opengl.GL12C", "org.lwjgl.opengl.GL13", "org.lwjgl.opengl.GL13C",
        "org.lwjgl.opengl.GL14", "org.lwjgl.opengl.GL14C", "org.lwjgl.opengl.GL15", "org.lwjgl.opengl.GL15C", "org.lwjgl.opengl.GL20", "org.lwjgl.opengl.GL20C",
        "org.lwjgl.opengl.GL21", "org.lwjgl.opengl.GL21C", "org.lwjgl.opengl.GL30", "org.lwjgl.opengl.GL30C", "org.lwjgl.opengl.GL31", "org.lwjgl.opengl.GL31C",
        "org.lwjgl.opengl.GL32", "org.lwjgl.opengl.GL32C", "org.lwjgl.opengl.GL33", "org.lwjgl.opengl.GL33C", "org.lwjgl.opengl.GL40", "org.lwjgl.opengl.GL40C",
        "org.lwjgl.opengl.GL41", "org.lwjgl.opengl.GL41C", "org.lwjgl.opengl.GL42", "org.lwjgl.opengl.GL42C", "org.lwjgl.opengl.GL43", "org.lwjgl.opengl.GL43C",
        "org.lwjgl.opengl.GL44", "org.lwjgl.opengl.GL44C", "org.lwjgl.opengl.GL45", "org.lwjgl.opengl.GL45C", "org.lwjgl.opengl.GL46", "org.lwjgl.opengl.GL46C",
        "org.lwjgl.opengl.ARBBaseInstance", "org.lwjgl.opengl.ARBBufferStorage", "org.lwjgl.opengl.ARBClearTexture", "org.lwjgl.opengl.ARBComputeShader",
        "org.lwjgl.opengl.ARBCopyImage", "org.lwjgl.opengl.ARBDebugOutput", "org.lwjgl.opengl.ARBDirectStateAccess", "org.lwjgl.opengl.ARBDrawBuffersBlend",
        "org.lwjgl.opengl.ARBFramebufferObject", "org.lwjgl.opengl.ARBIndirectParameters", "org.lwjgl.opengl.ARBInstancedArrays", "org.lwjgl.opengl.ARBMultiBind",
        "org.lwjgl.opengl.ARBRobustness", "org.lwjgl.opengl.ARBShaderImageLoadStore", "org.lwjgl.opengl.ARBShaderObjects", "org.lwjgl.opengl.ARBSync",
        "org.lwjgl.opengl.ARBTextureStorage", "org.lwjgl.opengl.ARBTextureView", "org.lwjgl.opengl.ARBTimerQuery", "org.lwjgl.opengl.ARBUniformBufferObject",
        "org.lwjgl.opengl.ARBVertexArrayObject", "org.lwjgl.opengl.ARBVertexAttribBinding", "org.lwjgl.opengl.EXTDebugLabel", "org.lwjgl.opengl.EXTDebugMarker",
        "org.lwjgl.opengl.EXTFramebufferBlit", "org.lwjgl.opengl.EXTFramebufferObject", "org.lwjgl.opengl.EXTGPUShader4", "org.lwjgl.opengl.EXTTextureStorage",
        "org.lwjgl.opengl.KHRDebug", "org.lwjgl.opengl.KHRRobustness"
}, remap = false)
public class MixinVulkanBackendListOpenGl {
}
