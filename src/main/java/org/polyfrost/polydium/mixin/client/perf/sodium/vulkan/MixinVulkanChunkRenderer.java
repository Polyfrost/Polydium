package org.polyfrost.polydium.mixin.client.perf.sodium.vulkan;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.GpuSampler;
import net.caffeinemc.mods.sodium.client.gl.buffer.GlTexelBuffer;
import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.SharedQuadIndexBuffer;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.ChunkRenderListIterable;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses;
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import net.caffeinemc.mods.sodium.client.util.FogParameters;
import org.polyfrost.polydium.client.perf.OcclusionCuller;
import org.polyfrost.polydium.vulkan.VoxyVulkan;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.polyfrost.polydium.vulkan.sodium.SodiumVulkan;
import org.spongepowered.asm.mixin.Final;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = DefaultChunkRenderer.class, remap = false)
public abstract class MixinVulkanChunkRenderer {
    @Shadow
    @Final
    private SharedQuadIndexBuffer sharedIndexBuffer;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @AllowInjector.OriginalCall(reason = "Polydium's profiler starts at HEAD and ends at RETURN, which a cancel at HEAD would skip")
    @WrapMethod(method = "render")
    private void polydium$renderVulkan(ChunkRenderMatrices matrices, CommandList commandList, ChunkRenderListIterable renderLists,
            TerrainRenderPass renderPass, CameraTransform camera, FogParameters parameters,
            boolean indexedRenderingEnabled, GpuSampler terrainSampler, GpuBufferSlice uniformBuffer,
            GlTexelBuffer sectionTimeInfoTexture, Operation<Void> original) {
        if (!VulkanActive.active) {
            original.call(matrices, commandList, renderLists, renderPass, camera, parameters, indexedRenderingEnabled, terrainSampler,
                    uniformBuffer, sectionTimeInfoTexture);
            return;
        }

        if (renderPass == DefaultTerrainRenderPasses.SOLID)
            OcclusionCuller.cull(renderLists, matrices, camera.x, camera.y, camera.z);

        SodiumVulkan.render(commandList, renderLists, renderPass, camera, indexedRenderingEnabled, this.sharedIndexBuffer,
                terrainSampler, uniformBuffer);
        if (VoxyVulkan.LOADED) VoxyVulkan.render((DefaultChunkRenderer) (Object) this, matrices, renderPass, camera, parameters);
    }
}
//?}
