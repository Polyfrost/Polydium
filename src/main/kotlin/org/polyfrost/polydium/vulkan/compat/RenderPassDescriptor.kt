package org.polyfrost.polydium.vulkan.compat

import com.mojang.renderpearl.api.textures.GpuTextureView
import java.util.Collections
import java.util.Optional
import java.util.OptionalDouble
import java.util.function.Supplier
import org.joml.Vector4fc

class RenderPassDescriptor private constructor(private val label: Supplier<String>) {
    @JvmField var colorAttachments: List<Attachment<Optional<Vector4fc>>?> = Collections.emptyList()

    @JvmField var depthAttachment: Attachment<OptionalDouble>? = null

    @JvmField var renderArea: RenderArea? = null
    private var ownColors: ArrayList<Attachment<Optional<Vector4fc>>?>? = null

    fun withColorAttachment(textureView: GpuTextureView): RenderPassDescriptor = this.withColorAttachment(textureView, Optional.empty())

    fun withColorAttachment(textureView: GpuTextureView, clearValue: Optional<Vector4fc>): RenderPassDescriptor {
        if (clearValue.isEmpty && this.colorAttachments.isEmpty() && this.ownColors == null) {
            var colors: List<Attachment<Optional<Vector4fc>>>? = lastColors
            if (colors == null || colors[0].textureView !== textureView) {
                colors = Collections.singletonList(Attachment<Optional<Vector4fc>>(textureView, Optional.empty()))
                lastColors = colors
            }
            this.colorAttachments = colors
            return this
        }
        this.addColorAttachment(Attachment(textureView, clearValue))
        return this
    }

    fun withUnusedColorAttachment(): RenderPassDescriptor {
        this.addColorAttachment(null)
        return this
    }

    private fun addColorAttachment(attachment: Attachment<Optional<Vector4fc>>?) {
        var colors = this.ownColors
        if (colors == null || colors !== this.colorAttachments) {
            colors = ArrayList(this.colorAttachments.size + 1)
            colors.addAll(this.colorAttachments)
            this.colorAttachments = colors
            this.ownColors = colors
        }
        colors.add(attachment)
    }

    fun withDepthAttachment(textureView: GpuTextureView): RenderPassDescriptor = this.withDepthAttachment(textureView, OptionalDouble.empty())

    fun withDepthAttachment(textureView: GpuTextureView, clearValue: OptionalDouble): RenderPassDescriptor {
        var depth: Attachment<OptionalDouble>? = lastDepth
        if (depth == null || depth.textureView !== textureView || !depth.clearValue.equals(clearValue)) {
            depth = Attachment(textureView, clearValue)
            lastDepth = depth
        }
        this.depthAttachment = depth
        return this
    }

    fun withRenderArea(renderArea: RenderArea): RenderPassDescriptor {
        this.renderArea = renderArea
        return this
    }

    fun label(): Supplier<String> = this.label

    fun colorAttachments(): List<Attachment<Optional<Vector4fc>>?> = this.colorAttachments

    fun depthAttachment(): Attachment<OptionalDouble>? = this.depthAttachment

    @JvmRecord data class Attachment<T>(val textureView: GpuTextureView, val clearValue: T)

    companion object {
        private var lastColors: List<Attachment<Optional<Vector4fc>>>? = null
        private var lastDepth: Attachment<OptionalDouble>? = null

        @JvmStatic fun create(label: Supplier<String>): RenderPassDescriptor = RenderPassDescriptor(label)
    }
}
