package org.polyfrost.polydium.vulkan

import com.mojang.blaze3d.systems.RenderSystem
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices
import net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.DefaultTerrainRenderPasses
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform
import net.caffeinemc.mods.sodium.client.util.FogParameters
import net.fabricmc.loader.api.FabricLoader
import org.polyfrost.polydium.client.perf.IrisShaders
import org.polyfrost.polydium.early.GlRedirect
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.util.OptionalDouble
import java.util.OptionalInt

/**
 * Voxy draws its distant terrain with raw OpenGL, from hooks in the Sodium method that the Vulkan terrain renderer replaces.
 */
object VoxyVulkan {
    @JvmField val LOADED = GlRedirect.active && FabricLoader.getInstance().isModLoaded("voxy")

    // added by a mixin of Voxy's, and null when another version doesn't have it
    private val RENDER: MethodHandle? = if (!LOADED) null else DefaultChunkRenderer::class.java.declaredMethods.firstOrNull {
        it.name == "doRender" && it.parameterTypes.contentEquals(arrayOf(ChunkRenderMatrices::class.java, TerrainRenderPass::class.java, CameraTransform::class.java, FogParameters::class.java))
    }?.let {
        it.isAccessible = true
        MethodHandles.lookup().unreflect(it)
    }

    @JvmStatic fun render(renderer: DefaultChunkRenderer, matrices: ChunkRenderMatrices, renderPass: TerrainRenderPass, camera: CameraTransform, fog: FogParameters) {
        // shortcut: no distant terrain with a shader pack, draw it with the pack's programs when players ask for it
        if (RENDER == null || renderPass !== DefaultTerrainRenderPasses.CUTOUT || IrisShaders.packInUse()) return
        val target = renderPass.target
        val color = target.colorTextureView ?: return
        // binds the framebuffer that Voxy expects from Sodium
        RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Voxy" }, color, OptionalInt.empty(), target.depthTextureView, OptionalDouble.empty()).use {
            RENDER.invoke(renderer, matrices, renderPass, camera, fog)
        }
    }
}
