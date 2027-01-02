package org.polyfrost.polydium.vulkan

//? if >= 26.1 {
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTextureView
import net.mehvahdjukaar.polytone.api.IShaderInputPatch
import net.mehvahdjukaar.polytone.api.IShaderInputs
import net.mehvahdjukaar.polytone.content.shaders.PolytoneRenderHooks

/** One pipeline's shader inputs, kept with the patches that apply to them until Polytone changes its patches. */
internal class PolytoneInputs(private val pipeline: RenderPipeline, private val names: Set<String>) : IShaderInputs {
    private var pass: VulkanRenderPass? = null
    private var patches: List<IShaderInputPatch> = emptyList()
    private var generation = -1

    fun bind(pass: VulkanRenderPass) {
        val current = PolytoneRenderHooks.inputPatchesGeneration()
        if (this.generation != current) {
            this.patches = PolytoneRenderHooks.inputPatchesFor(this)
            this.generation = current
        }
        if (this.patches.isEmpty()) return
        this.pass = pass
        for (i in this.patches.indices) this.patches[i].bindToShader(this)
        this.pass = null
    }

    override fun hasUniform(name: String): Boolean = name in this.names

    override fun setUniform(name: String, value: GpuBufferSlice) {
        if (this.hasUniform(name)) this.pass?.setUniform(name, value)
    }

    override fun setSampler(name: String, texture: GpuTextureView, sampler: GpuSampler) {
        if (this.hasUniform(name)) this.pass?.bindTexture(name, texture, sampler)
    }

    override fun programId(): Int = NO_PROGRAM

    override fun pipeline(): RenderPipeline = this.pipeline

    companion object {
        const val NO_PROGRAM = -1
    }
}
//?}
