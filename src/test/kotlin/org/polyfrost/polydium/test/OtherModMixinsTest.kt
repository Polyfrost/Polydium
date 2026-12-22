package org.polyfrost.polydium.test

import com.google.gson.JsonParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfSystemProperty
import org.objectweb.asm.ClassReader
import org.objectweb.asm.Handle
import org.objectweb.asm.Type
import org.objectweb.asm.tree.AnnotationNode
import org.objectweb.asm.tree.ClassNode
import org.objectweb.asm.tree.InvokeDynamicInsnNode
import org.objectweb.asm.tree.MethodInsnNode
import org.spongepowered.asm.mixin.Mixin
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged
import java.nio.file.Files
import java.nio.file.Path

@EnabledIfSystemProperty(named = "polydium.modTest", matches = "true")
class OtherModMixinsTest {
    @Test
    fun `mixins apply with the mods they target`() {
        val targets = targets()
        assertTrue(targets.isNotEmpty())
        val failures = targets.mapNotNull { target ->
            runCatching { Class.forName(target, false, javaClass.classLoader) }.exceptionOrNull()?.let { "$target\n${it.stackTraceToString()}" }
        }

        assertEquals("", failures.joinToString("\n"))
        assertEquals(OTHER_VERSIONS.sorted(), targets.flatMap(::unmatchedHooks).distinct().sorted())
    }

    /** Every class Polydium has a mixin for that exists in this run. */
    private fun targets(): List<String> {
        val config = resource("mixins.polydium.json")!!.reader().use { JsonParser.parseReader(it) }.asJsonObject
        val mixins = listOf("mixins", "client", "server").flatMap { config.getAsJsonArray(it)?.toList().orEmpty() }
        return mixins.flatMap { mixin ->
            val node = read(resource("${config["package"].asString}.${mixin.asString}".replace('.', '/') + ".class")!!.use { it.readBytes() })
            val annotation = node.invisibleAnnotations.single { it.desc == Type.getDescriptor(Mixin::class.java) }
            annotation.list("value").map { (it as Type).className } + annotation.list("targets").map { (it as String).replace('/', '.') }
        }.distinct().filter { resource(it.replace('.', '/') + ".class") != null }
    }

    /** Injector handlers that were merged into the class but that nothing in it calls. */
    private fun unmatchedHooks(target: String): List<String> {
        val exported = Path.of(".mixin.out/class", target.replace('.', '/') + ".class")
        if (!Files.exists(exported)) return emptyList()

        val node = read(Files.readAllBytes(exported))
        val called = HashSet<String>()
        for (instruction in node.methods.flatMap { it.instructions }) {
            if (instruction is MethodInsnNode) called += instruction.name + instruction.desc
            if (instruction is InvokeDynamicInsnNode) instruction.bsmArgs.filterIsInstance<Handle>().forEach { called += it.name + it.desc }
        }
        return node.methods.filter { '$' in it.name && it.name + it.desc !in called }.mapNotNull { method ->
            val merged = method.visibleAnnotations.orEmpty().find { it.desc == Type.getDescriptor(MixinMerged::class.java) }
            val mixin = merged?.values?.let { it[it.indexOf("mixin") + 1] as String }
            if (mixin?.startsWith("org.polyfrost.polydium.") == true && INJECTOR.containsMatchIn(method.name)) "${mixin.substringAfterLast('.')}.${method.name.substringAfter("polydium$")}" else null
        }
    }

    private fun AnnotationNode.list(key: String): List<*> = values.orEmpty().let { if (key in it) it[it.indexOf(key) + 1] as List<*> else emptyList<Any>() }

    private fun read(bytes: ByteArray) = ClassNode().also { ClassReader(bytes).accept(it, 0) }

    private fun resource(name: String) = javaClass.classLoader.getResourceAsStream(name)

    private companion object {
        // Hooks for other versions of the mods, or for mods that are not in deps.mod_test
        val OTHER_VERSIONS = listOf(
            "MixinFpsLimitSodium.sliderMax",
            "MixinFpsLimitSodium.sliderMaxLambda",
            "MixinIrisParticleIdPerThread.setWorkerParticleId",
            "MixinIrisParticleIdPerThread.workerParticleId",
            "MixinPunchyIrisHandRendererCache.skipWithoutIris",
            "MixinCirrusSkyRenderer.keepCirrusDepth",
            "MixinSamplerContextCacheRelease.track",
            "MixinSamplerContextCacheRelease.release",
            "MixinMapProcessor.queryVramOncePerSecond"
        )

        // Mixin and MixinExtras rename an injector's handler to type$id$name
        val INJECTOR = Regex("^[a-zA-Z]+\\$[a-z]{3}\\d{3}\\$")
    }
}
