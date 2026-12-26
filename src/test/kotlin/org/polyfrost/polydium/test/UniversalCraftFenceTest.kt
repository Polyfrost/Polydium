package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.InsnList
import org.objectweb.asm.tree.MethodInsnNode
import org.objectweb.asm.tree.MethodNode
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin

class UniversalCraftFenceTest {
    private val helper = "org/polyfrost/polydium/vulkan/UniversalCraftVulkan"

    @Test
    fun `injected fence calls match the methods of the Vulkan helper`() {
        val bytes = javaClass.classLoader.getResourceAsStream("$helper.class")?.use { it.readBytes() }
        assumeTrue(bytes != null, "only the Vulkan backport has the helper")
        val methods = ClassNode().also { ClassReader(bytes).accept(it, ClassReader.SKIP_CODE) }.methods.map { it.name + it.desc }
        val inject = PolydiumMixinPlugin::class.java.getDeclaredMethod("universalCraftVulkan", String::class.java, MethodNode::class.java)
        inject.isAccessible = true

        for ((name, desc) in listOf("glFenceSync" to "(II)Ljava/lang/Long;", "glClientWaitSync" to "(JIJ)I", "glDeleteSync" to "(J)V")) {
            val body = inject.invoke(null, "gg/essential/universal/UGraphics", MethodNode(Opcodes.ACC_STATIC, name, desc, null, null)) as InsnList
            val calls = body.filterIsInstance<MethodInsnNode>().filter { it.owner == helper }
            assertTrue(calls.isNotEmpty(), name)
            for (call in calls) assertTrue(call.name + call.desc in methods, "${call.name}${call.desc} is not in $methods")
        }
    }
}
