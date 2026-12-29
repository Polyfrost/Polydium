package org.polyfrost.polydium.test

import com.bawnorton.mixinsquared.TargetHandler
import com.bawnorton.mixinsquared.adjuster.tools.AdjustableAnnotationNode
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.objectweb.asm.Type
import org.objectweb.asm.tree.AnnotationNode
import org.objectweb.asm.tree.MethodNode
import org.polyfrost.polydium.compat.IrisMixinTweaks
import org.polyfrost.polydium.vulkan.IrisVulkanGate
import org.spongepowered.asm.mixin.injection.Inject

class IrisMixinTweaksTest {
    private fun adjust(targetMixin: String): AdjustableAnnotationNode? {
        val handler = MethodNode().apply {
            visibleAnnotations = mutableListOf(AnnotationNode(Type.getDescriptor(TargetHandler::class.java)).apply {
                values = mutableListOf<Any>("mixin", targetMixin, "name", "submitWithoutItems")
            })
        }
        val inject = AdjustableAnnotationNode.fromNode(AnnotationNode(Type.getDescriptor(Inject::class.java)))
        return IrisMixinTweaks().adjust(listOf("net.minecraft.client.renderer.state.ParticlesRenderState"), "example.MixinParticles", handler, inject)
    }

    @Test
    fun dropsHandlersTargetingIrisMixinsOnlyWhileIrisIsGated() {
        val irisMixin = "net.irisshaders.iris.mixin.fantastic.MixinParticlesRenderState"
        assertNotNull(adjust(irisMixin))
        IrisVulkanGate.applied = true
        try {
            assertNull(adjust(irisMixin))
            assertNotNull(adjust("example.OtherMixin"))
        } finally {
            IrisVulkanGate.applied = false
        }
    }
}
