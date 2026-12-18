package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Opcodes
import org.objectweb.asm.Type
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.FieldInsnNode
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.injection.struct.Constructor
import java.nio.file.Files
import java.nio.file.Path

class MixinInitialiserTest {
    // Mixin guesses which constructor lines are field initialisers from the line number table and silently drops the
    // rest, e.g. every initialised field but the last when annotations sit on their own line
    @Test
    fun `mixin field initialisers are copied into targets`() {
        val mixinDescriptor = Type.getDescriptor(Mixin::class.java)
        val mixins = mixinClasses().filter { node -> node.invisibleAnnotations.orEmpty().any { it.desc == mixinDescriptor } }
        assertTrue(mixins.isNotEmpty())

        val dropped = mixins.flatMap { node ->
            val ctor = node.methods.singleOrNull { it.name == "<init>" } ?: return@flatMap emptyList()
            val range = Constructor.getRange(ctor)
            val copied = if (range.isValid) range.apply(ctor.instructions, false).toSet() else emptySet()
            ctor.instructions.filter { it.opcode == Opcodes.PUTFIELD && it !in copied }
                .map { "${node.name}.${(it as FieldInsnNode).name}" }
        }
        assertEquals(emptyList<String>(), dropped)
    }

    private fun mixinClasses(): List<ClassNode> =
        javaClass.classLoader.getResources("org/polyfrost/polydium/mixin").toList()
            .filter { it.protocol == "file" }
            .flatMap { url -> Files.walk(Path.of(url.toURI())).use { paths -> paths.filter { it.toString().endsWith(".class") }.toList() } }
            .map { path -> ClassNode().also { ClassReader(Files.readAllBytes(path)).accept(it, 0) } }
}
