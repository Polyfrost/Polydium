package org.polyfrost.polydium.early

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.analysis.Analyzer
import org.objectweb.asm.tree.analysis.BasicVerifier

class GlRedirectTest {
    private fun node(name: String): ClassNode {
        val node = ClassNode()
        val bytes = requireNotNull(javaClass.classLoader.getResourceAsStream("$name.class")) { "Missing $name" }.use { it.readBytes() }
        ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG or ClassReader.SKIP_FRAMES)
        return node
    }

    private fun bindings(): List<ClassNode> {
        val mixin = node("org/polyfrost/polydium/mixin/client/perf/vulkan/backport/MixinVulkanBackendListOpenGl")
        val annotation = mixin.invisibleAnnotations.single { it.desc.endsWith("/Mixin;") }
        val targets = annotation.values[annotation.values.indexOf("targets") + 1] as List<*>
        return targets.map { node((it as String).replace('.', '/')) }
    }

    // a name or signature that LWJGL doesn't have would leave the function silently unimplemented
    @Test
    fun `the bindings call every implementation and stay valid`() {
        val ours = "org/polyfrost/polydium/gl/"
        val called = HashSet<String>()
        GlRedirect.active = true
        try {
            for (binding in bindings()) {
                GlRedirect.transform(binding)
                for (method in binding.methods) {
                    Analyzer(BasicVerifier()).analyze(binding.name, method)
                    for (call in method.instructions) if (call is MethodInsnNode && call.owner.startsWith(ours)) called.add("${call.owner}.${call.name}${call.desc}")
                }
            }
        } finally {
            GlRedirect.active = false
        }

        val implemented = called.map { it.substringBefore('.') }.toSet() - "${ours}NativeArrays"
        val unreachable = implemented.map(::node).flatMap { owner ->
            owner.methods.filter { it.access and Opcodes.ACC_PUBLIC != 0 && (it.name.startsWith("gl") || it.name.startsWith("ngl")) }.map { "${owner.name}.${it.name}${it.desc}" }
        } - called
        assertEquals(emptyList<String>(), unreachable)
    }
}
