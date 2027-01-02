package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.objectweb.asm.Opcodes
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.FieldNode
import org.objectweb.asm.tree.MethodNode
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin

/**
 * A mod version without a member that a mixin shadows has to turn that mixin off: Mixin would crash the game.
 */
class ShadowMembersTest {
    private fun target(members: List<String>) = ClassNode().apply {
        for (member in members) {
            val (name, desc) = member.removePrefix("static ").split(" ")
            val access = Opcodes.ACC_PUBLIC or if (member.startsWith("static ")) Opcodes.ACC_STATIC else 0
            if (desc.startsWith("(")) methods.add(MethodNode(access, name, desc, null, null))
            else fields.add(FieldNode(access, name, desc, null, null))
        }
    }

    @Test
    fun everyMemberIsNeeded() {
        for (members in listOf(PolydiumMixinPlugin.ETF_IDLE_MOUNT_MEMBERS, PolydiumMixinPlugin.EMPTY_LOOKUP_MEMBERS, PolydiumMixinPlugin.BOBBY_STORAGE_MEMBERS)) {
            assertTrue(PolydiumMixinPlugin.hasMembers(target(members), members))
            for (missing in members) {
                assertFalse(PolydiumMixinPlugin.hasMembers(target(members - missing), members)) { missing }
                val other = if (missing.startsWith("static ")) missing.removePrefix("static ") else "static $missing"
                assertFalse(PolydiumMixinPlugin.hasMembers(target(members - missing + other), members)) { other }
            }
        }
    }

    @Test
    fun bobbyHasToCreateItsFolderOnOpen() {
        val storage = target(listOf("<init> ()V"))
        assertFalse(PolydiumMixinPlugin.createsFolderOnOpen(storage))
        storage.methods.single().visitMethodInsn(
            Opcodes.INVOKESTATIC,
            "java/nio/file/Files",
            "createDirectories",
            "(Ljava/nio/file/Path;[Ljava/nio/file/attribute/FileAttribute;)Ljava/nio/file/Path;",
            false,
        )
        assertTrue(PolydiumMixinPlugin.createsFolderOnOpen(storage))
    }
}
