package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import com.mojang.renderpearl.api.commands.RenderPass.RenderArea
//? if >= 26.4 {
import com.mojang.renderpearl.api.commands.RenderPassDescriptor
import com.mojang.renderpearl.api.pipeline.RenderPassLayout
//?}
import com.mojang.renderpearl.api.textures.GpuTextureView
import org.joml.Vector2i

import java.util.function.IntFunction
//? if >= 26.4
import java.util.function.Supplier

object IrisMixedSizes {
    // Bigger than any texture, so a target with a fixed size never looks like one that scales with the window
    const val PROBE: Int = 1 shl 30

    @JvmField
    val SCREEN: Set<Vector2i> = setOf(Vector2i(PROBE, PROBE))

    @JvmStatic
    fun sizes(drawBuffers: IntArray, size: IntFunction<Vector2i>): Set<Vector2i> =
        if (drawBuffers.isEmpty()) SCREEN else drawBuffers.mapTo(HashSet()) { size.apply(it) }

    fun clip(area: RenderArea, attachments: List<Vector2i>): RenderArea {
        var width = area.width()
        var height = area.height()
        for (attachment in attachments) {
            width = minOf(width, attachment.x - area.x())
            height = minOf(height, attachment.y - area.y())
        }
        return if (width == area.width() && height == area.height()) area else RenderArea(area.x(), area.y(), width, height)
    }

    @JvmStatic
    fun clip(area: RenderArea, colors: List<GpuTextureView>, depth: GpuTextureView?): RenderArea =
        clip(area, (colors + listOfNotNull(depth)).map { Vector2i(it.getWidth(0), it.getHeight(0)) })

    //? if >= 26.4 {
    // The vanilla builder rejects attachments of different sizes. This one clips the pass to the area they share
    class DescriptorBuilder(private val label: Supplier<String>, private val layout: RenderPassLayout) : RenderPassDescriptor.Builder(label, layout) {
        private val attachments = ArrayList<RenderPassDescriptor.Attachment>()

        override fun withAttachment(attachment: RenderPassDescriptor.Attachment) {
            this.attachments.add(attachment)
        }

        override fun build(area: RenderArea): RenderPassDescriptor =
            RenderPassDescriptor(this.label, this.layout, this.attachments, clip(area, this.attachments.map { it.textureView() }, null))
    }
    //?}
}
//?}
