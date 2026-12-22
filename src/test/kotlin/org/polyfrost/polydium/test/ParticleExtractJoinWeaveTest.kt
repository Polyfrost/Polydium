package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import net.minecraft.SharedConstants
import net.minecraft.client.particle.ParticleEngine
import net.minecraft.server.Bootstrap
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.objectweb.asm.ClassReader
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.FieldInsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.polyfrost.polydium.client.perf.ParticleExtractJoins.Join
import org.spongepowered.asm.mixin.MixinEnvironment
import org.spongepowered.asm.mixin.transformer.IMixinTransformer

/** Weaves the joins into the game's ParticleEngine with each lifecycle method in turn missing under its own name. */
class ParticleExtractJoinWeaveTest {
    private val engine = ParticleEngine::class.java.name
    private val methods = mapOf("tick" to Join.TICK, "setLevel" to Join.SET_LEVEL, "clearParticles" to Join.CLEAR_PARTICLES)

    /** The join each of [methods] records after weaving, by method name. */
    private fun weave(missing: String?): Map<String, Join> {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        val environment = MixinEnvironment.getCurrentEnvironment()
        environment.setOption(MixinEnvironment.Option.REFMAP_REMAP, false)
        val node = ClassNode()
        ClassReader(ParticleEngine::class.java.getResourceAsStream("ParticleEngine.class")!!.readBytes()).accept(node, 0)
        for (method in node.methods) {
            if (method.name == missing) method.name = "replaced"
            for (insn in method.instructions)
                if (insn is MethodInsnNode && insn.owner == node.name && insn.name == missing) insn.name = "replaced"
        }
        assertTrue((environment.activeTransformer as IMixinTransformer).transformClass(environment, engine, node))
        return node.methods.filter { it.name in methods }.mapNotNull { method ->
            val handler = method.instructions.filterIsInstance<MethodInsnNode>().firstOrNull { "polydium\$joinExtractBefore" in it.name } ?: return@mapNotNull null
            val join = node.methods.single { it.name == handler.name }.instructions.filterIsInstance<FieldInsnNode>().single()
            method.name to Join.valueOf(join.name)
        }.toMap()
    }

    @Test
    fun `the unchanged engine gets every lifecycle join`() {
        assertEquals(methods, weave(null))
    }

    @Test
    fun `a missing lifecycle method loads fine and its join never runs`() {
        for (missing in methods.keys) assertEquals(methods - missing, weave(missing), "without $missing")
    }
}
//?}
