package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import net.minecraft.SharedConstants
import net.minecraft.client.particle.ParticleEngine
//? if >= 26.1 && < 26.2
//import net.minecraft.client.renderer.LevelRenderer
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

/**
 * Weaves the joins into the game's own classes, ParticleEngine with each lifecycle method in turn missing under its own name.
 */
class ParticleExtractJoinWeaveTest {
    private val methods = mapOf("tick" to Join.TICK, "setLevel" to Join.SET_LEVEL, "clearParticles" to Join.CLEAR_PARTICLES)

    /**
     * The join each of [methods] records after weaving, by method name.
     */
    private fun weave(missing: String?, target: Class<*> = ParticleEngine::class.java, methods: Map<String, Join> = this.methods): Map<String, Join> {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        val environment = MixinEnvironment.getCurrentEnvironment()
        environment.setOption(MixinEnvironment.Option.REFMAP_REMAP, false)
        val node = ClassNode()
        ClassReader(target.getResourceAsStream("${target.simpleName}.class")!!.readBytes()).accept(node, 0)
        for (method in node.methods) {
            if (method.name == missing) method.name = "replaced"
            for (insn in method.instructions)
                if (insn is MethodInsnNode && insn.owner == node.name && insn.name == missing) insn.name = "replaced"
        }
        assertTrue((environment.activeTransformer as IMixinTransformer).transformClass(environment, target.name, node))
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

    //? if >= 26.1 && < 26.2 {
    /*@Test
    fun `the level renderer joins before it throws the terrain away`() {
        val allChanged = mapOf("allChanged" to Join.ALL_CHANGED)
        assertEquals(allChanged, weave(null, LevelRenderer::class.java, allChanged))
    }
    *///?}
}
//?}
