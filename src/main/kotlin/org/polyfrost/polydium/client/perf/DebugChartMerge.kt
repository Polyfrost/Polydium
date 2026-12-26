package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import com.mojang.blaze3d.vertex.VertexConsumer
//? if >= 26.4 {
import net.minecraft.client.gui.GuiPipeline
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderPipeline
*///?}
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState
import net.minecraft.client.renderer.state.gui.GuiElementRenderState
import net.minecraft.client.renderer.state.gui.GuiRenderState
//?} else {
/*import net.minecraft.client.gui.render.state.ColoredRectangleRenderState
import net.minecraft.client.gui.render.state.GuiElementRenderState
import net.minecraft.client.gui.render.state.GuiRenderState
*///?}

import java.util.Objects

object DebugChartMerge {
    private val HELD = ArrayList<ColoredRectangleRenderState>()
    private var target: GuiRenderState? = null
    private var merging = false
    private var submitting = false

    @JvmStatic fun begin() {
        flush()
        merging = true
    }

    @JvmStatic fun end() {
        try {
            flush()
        } finally {
            merging = false
        }
    }

    @JvmStatic fun hold(state: GuiRenderState, element: GuiElementRenderState): Boolean {
        if (!merging || submitting) {
            return false
        }
        if (element !is ColoredRectangleRenderState || element.bounds() == null) {
            flush()
            return false
        }
        if (!HELD.isEmpty() && (target !== state || !mergeable(HELD[0], element))) {
            flush()
        }
        target = state
        HELD.add(element)
        return true
    }

    @JvmStatic fun flush() {
        if (submitting || HELD.isEmpty()) {
            return
        }
        submitting = true
        try {
            val element = if (HELD.size == 1) HELD[0] else Merged(java.util.List.copyOf(HELD))
            //? if >= 26.1 {
            target?.addGuiElement(element)
            //?} else {
            /*target?.submitGuiElement(element)
            *///?}
        } finally {
            HELD.clear()
            target = null
            submitting = false
        }
    }

    @JvmStatic private fun mergeable(first: ColoredRectangleRenderState, next: ColoredRectangleRenderState): Boolean {
        return first.pipeline() === next.pipeline()
            && first.textureSetup() == next.textureSetup()
            && first.scissorArea() == next.scissorArea()
    }

    @Suppress("CAN_BE_VAL") // the compiler misses writes that follow in the same init block
    private class Merged(private val rectangles: List<ColoredRectangleRenderState>) : GuiElementRenderState {
        private val bounds: ScreenRectangle

        init {
            var left = Int.MAX_VALUE
            var top = Int.MAX_VALUE
            var right = Int.MIN_VALUE
            var bottom = Int.MIN_VALUE
            for (rectangle in rectangles) {
                val area = rectangle.bounds()
                // hold only keeps elements with bounds
                if (area != null) {
                    left = Math.min(left, area.left())
                    top = Math.min(top, area.top())
                    right = Math.max(right, area.right())
                    bottom = Math.max(bottom, area.bottom())
                }
            }
            this.bounds = ScreenRectangle(left, top, right - left, bottom - top)
        }

        override fun buildVertices(consumer: VertexConsumer) {
            for (rectangle in this.rectangles) {
                rectangle.buildVertices(consumer)
            }
        }

        override fun pipeline(): /*? if >= 26.4 {*/GuiPipeline/*?} else {*//*RenderPipeline*//*?}*/ = this.rectangles[0].pipeline()

        override fun textureSetup(): TextureSetup = this.rectangles[0].textureSetup()

        override fun scissorArea(): ScreenRectangle? = this.rectangles[0].scissorArea()

        override fun bounds(): ScreenRectangle = this.bounds
    }
}
//?}
