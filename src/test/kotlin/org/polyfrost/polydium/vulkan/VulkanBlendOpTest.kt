package org.polyfrost.polydium.vulkan

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.vulkan.compat.BlendOp

class VulkanBlendOpTest {
    @Test
    fun `reads the color blend op from the pipeline location`() {
        assertEquals(BlendOp.REVERSE_SUBTRACT, VulkanRenderPipeline.colorBlendOp("pipeline/gui_textured_subtract_op_reverse_subtract"))
        assertEquals(BlendOp.MIN, VulkanRenderPipeline.colorBlendOp("pipeline/particle_darken_op_min"))
        assertEquals(BlendOp.MAX, VulkanRenderPipeline.colorBlendOp("pipeline/particle_lighten_op_max"))
        assertEquals(BlendOp.ADD, VulkanRenderPipeline.colorBlendOp("pipeline/gui_textured"))
    }
}
