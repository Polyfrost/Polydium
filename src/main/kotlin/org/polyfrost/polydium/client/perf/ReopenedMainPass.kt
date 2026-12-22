package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.commands.GpuQueryPool
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline
import com.mojang.renderpearl.api.pipeline.IndexType
import com.mojang.renderpearl.api.textures.GpuSampler
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.renderpearl.util.TextureViewAndSampler
import java.nio.ByteBuffer
import java.nio.IntBuffer
import java.util.Optional
import java.util.OptionalDouble
import java.util.function.Consumer
import java.util.function.Supplier
import org.lwjgl.PointerBuffer
//? if >= 26.4 {
import com.mojang.renderpearl.api.pipeline.RenderPassLayout
import net.minecraft.client.renderer.RenderPassLayouts
//?}

internal class ReopenedMainPass internal constructor(private val target: RenderTarget, private val setup: Consumer<RenderPass>?) : RenderPass, TextureList.Binder {
    private val groups: MutableList<Supplier<String>> = ArrayList()
    private var real: RenderPass? = null
    private var scissor: IntArray? = null

    //? if >= 26.4 {
    private var viewport: IntArray? = null
    private var subpass = 0

    //?}
    private var closed = false

    internal fun suspend() {
        val open = this.real

        if (open == null)
            return

        this.real = null

        for (i in this.groups.indices)
            open.popDebugGroup()

        open.close()
    }

    private fun real(): RenderPass {
        var open: RenderPass? = this.real

        if (open != null)
            return open

        if (this.closed)
            throw IllegalStateException("Can't use a closed render pass")

        val color = this.target.colorTextureView ?: throw IllegalStateException("The main target has no color texture")
        //? if >= 26.4 {
        open = RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Main" }, RenderPassLayouts.COLOR_DEPTH, color, Optional.empty(), this.target.depthTextureView, OptionalDouble.empty())

        for (i in 0 until this.subpass)
            open.nextSubpass()
        //?} else
        //open = RenderSystem.getDevice().createCommandEncoder().createRenderPass({ "Main" }, color, Optional.empty(), this.target.depthTextureView, OptionalDouble.empty())

        RenderSystem.bindDefaultUniforms(open)

        this.setup?.accept(open)

        for (group in this.groups)
            open.pushDebugGroup(group)

        //? if >= 26.4 {
        val viewport = this.viewport
        if (viewport != null)
            open.setViewport(viewport[0], viewport[1], viewport[2], viewport[3])
        //?}

        val scissor = this.scissor
        if (scissor != null)
            open.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3])

        this.real = open

        return open
    }

    override fun `polydium$bindTexture`(name: String, binding: TextureViewAndSampler): Boolean {
        val binder = this.real() as? TextureList.Binder
        return binder != null && binder.`polydium$bindTexture`(name, binding)
    }

    //? if >= 26.4 {
    override fun layout(): RenderPassLayout = RenderPassLayouts.COLOR_DEPTH

    override fun activeSubpass(): RenderPassLayout.Subpass = RenderPassLayouts.COLOR_DEPTH.subpass(this.subpass)

    override fun nextSubpass() {
        this.real().nextSubpass()
        this.subpass++
    }

    override fun setUniform(name: String, textureView: GpuTextureView?) {
        this.real().setUniform(name, textureView)
    }

    override fun setViewport(x: Int, y: Int, width: Int, height: Int) {
        this.viewport = intArrayOf(x, y, width, height)
        this.real().setViewport(x, y, width, height)
    }
    //?}

    override fun pushDebugGroup(label: Supplier<String>) {
        this.groups.add(label)

        this.real?.pushDebugGroup(label)
    }

    override fun popDebugGroup() {
        if (!this.groups.isEmpty())
            this.groups.removeLast()

        this.real?.popDebugGroup()
    }

    override fun writeTimestamp(pool: GpuQueryPool, index: Int) {
        this.real().writeTimestamp(pool, index)
    }

    override fun setPipeline(pipeline: CompiledRenderPipeline) {
        this.real().setPipeline(pipeline)
    }

    override fun setUniform(name: String, textureView: GpuTextureView?, sampler: GpuSampler?) {
        this.real().setUniform(name, textureView, sampler)
    }

    override fun setUniform(name: String, value: GpuBuffer) {
        this.real().setUniform(name, value)
    }

    override fun setUniform(name: String, value: GpuBufferSlice) {
        this.real().setUniform(name, value)
    }

    override fun pushConstants(value: ByteBuffer) {
        this.real().pushConstants(value)
    }

    override fun enableScissor(x: Int, y: Int, width: Int, height: Int) {
        this.scissor = intArrayOf(x, y, width, height)
        this.real().enableScissor(x, y, width, height)
    }

    override fun disableScissor() {
        this.scissor = null

        this.real?.disableScissor()
    }

    override fun setVertexBuffer(slot: Int, vertexBuffer: GpuBufferSlice?) {
        this.real().setVertexBuffer(slot, vertexBuffer)
    }

    override fun setIndexBuffer(indexBuffer: GpuBuffer, indexType: IndexType) {
        this.real().setIndexBuffer(indexBuffer, indexType)
    }

    override fun drawIndexed(indexCount: Int, instanceCount: Int, firstIndex: Int, vertexOffset: Int, firstInstance: Int) {
        this.real().drawIndexed(indexCount, instanceCount, firstIndex, vertexOffset, firstInstance)
    }

    override fun multiDrawIndexed(drawParameters: IntBuffer, instanceCount: Int, firstInstance: Int, drawCount: Int) {
        this.real().multiDrawIndexed(drawParameters, instanceCount, firstInstance, drawCount)
    }

    override fun multiDrawIndexed(firstIndexOffsets: PointerBuffer, indexCounts: IntBuffer, vertexOffsets: IntBuffer, drawCount: Int) {
        this.real().multiDrawIndexed(firstIndexOffsets, indexCounts, vertexOffsets, drawCount)
    }

    override fun drawIndexedIndirect(commands: GpuBufferSlice, drawCount: Int) {
        this.real().drawIndexedIndirect(commands, drawCount)
    }

    //? if >= 26.4 {
    override fun <T : Any> drawMultipleIndexed(draws: Collection<RenderPass.Draw<T>>, dynamicUniforms: Collection<String>, uniformArgument: T) {
        this.real().drawMultipleIndexed(draws, dynamicUniforms, uniformArgument)
    }
    //?} else {
    /*
    override fun <T : Any> drawMultipleIndexed(draws: Collection<RenderPass.Draw<T>>, defaultIndexBuffer: GpuBuffer?, defaultIndexType: IndexType?, dynamicUniforms: Collection<String>, uniformArgument: T) {
        this.real().drawMultipleIndexed(draws, defaultIndexBuffer, defaultIndexType, dynamicUniforms, uniformArgument)
    }
    *///?}

    override fun draw(vertexCount: Int, instanceCount: Int, firstVertex: Int, firstInstance: Int) {
        this.real().draw(vertexCount, instanceCount, firstVertex, firstInstance)
    }

    override fun multiDraw(drawParameters: IntBuffer, instanceCount: Int, firstInstance: Int, drawCount: Int) {
        this.real().multiDraw(drawParameters, instanceCount, firstInstance, drawCount)
    }

    override fun multiDraw(firstVertices: IntBuffer, vertexCounts: IntBuffer, drawCount: Int) {
        this.real().multiDraw(firstVertices, vertexCounts, drawCount)
    }

    override fun drawIndirect(commands: GpuBufferSlice, drawCount: Int) {
        this.real().drawIndirect(commands, drawCount)
    }

    override fun close() {
        if (this.closed)
            return

        val open = this.real

        this.real = null
        this.closed = true
        MainPassSwap.closed(this)

        open?.close()
    }
}
//?}
