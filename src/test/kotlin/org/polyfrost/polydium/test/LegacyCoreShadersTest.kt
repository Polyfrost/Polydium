package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
//? if >= 26.3 {
import net.minecraft.client.renderer.ShaderManager
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackLocationInfo
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.PathPackResources
import net.minecraft.server.packs.repository.PackSource
import net.minecraft.server.packs.resources.MultiPackResourceManager
import net.minecraft.server.packs.resources.Resource
import net.minecraft.server.packs.resources.ResourceManager
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.util.Optional
import kotlin.io.path.createDirectories
import kotlin.io.path.writeText
//?}
import org.polyfrost.polydium.client.LegacyCoreShaders

class LegacyCoreShadersTest {
    @Test
    fun `detects pre-26_3 imports`() {
        assertTrue(LegacyCoreShaders.isLegacy("shaders/core/rendertype_text.fsh", "#version 330\n\n#moj_import <minecraft:fog.glsl>\nlayout(location = 0) out vec4 fragColor;\n"))
        assertTrue(LegacyCoreShaders.isLegacy("shaders/include/fog.glsl", "#moj_import <minecraft:globals.glsl>\n"))
    }

    @Test
    fun `detects pre-26_3 core shaders without location qualifiers`() {
        assertTrue(LegacyCoreShaders.isLegacy("shaders/core/gui.vsh", "#version 330\nin vec3 Position;\nout vec4 vertexColor;\n"))
        assertFalse(LegacyCoreShaders.isLegacy("shaders/core/gui.vsh", "#version 330\n#include <minecraft:projection.glsl>\nlayout(location = 0) in vec3 Position;\n"))
        assertFalse(LegacyCoreShaders.isLegacy("shaders/core/gui.fsh", "#version 330\nlayout (location=0) out vec4 fragColor;\n"))
    }

    @Test
    fun `detects pre-26_3 includes with a version directive`() {
        assertTrue(LegacyCoreShaders.isLegacy("shaders/include/dynamictransforms.glsl", "#version 330\n\nlayout(std140) uniform DynamicTransforms {\n};\n"))
        assertFalse(LegacyCoreShaders.isLegacy("shaders/include/dynamictransforms.glsl", "layout(std140) uniform DynamicTransforms {\n};\n"))
    }

    @Test
    fun `ignores non-shader files`() {
        assertFalse(LegacyCoreShaders.isLegacy("shaders/post/blur.json", "{}"))
    }

    //? if >= 26.3 {
    private fun pack(dir: Path, id: String, vararg files: Pair<String, String>): PackResources {
        for ((name, text) in files) {
            val file = dir.resolve(id).resolve(name)
            file.parent.createDirectories()
            file.writeText(text)
        }
        return PathPackResources(PackLocationInfo(id, Component.literal(id), PackSource.DEFAULT, Optional.empty()), dir.resolve(id))
    }

    @Test
    fun `skips every pack with a legacy shader, along with its filter`(@TempDir dir: Path) {
        val modern = "layout(location = 0) in vec3 Position;"
        val legacy = "in vec3 Position;"
        val vsh = "assets/minecraft/shaders/core/gui.vsh"
        val fsh = "assets/minecraft/shaders/core/gui.fsh"
        val filter = """{"pack": {"description": "", "min_format": 1, "max_format": 9999}, "filter": {"block": [{"path": "shaders/.*"}]}}"""
        val manager = MultiPackResourceManager(PackType.CLIENT_RESOURCES, listOf(
            pack(dir, "vanilla", vsh to modern, fsh to modern),
            pack(dir, "mod", "assets/mod/shaders/core/glint.vsh" to legacy),
            pack(dir, "below", vsh to legacy, fsh to modern),
            pack(dir, "top", vsh to legacy, "assets/minecraft/shaders/core/own.fsh" to modern, "pack.mcmeta" to filter)
        ))
        val packs = sortedSetOf<String>()
        val files = LegacyCoreShaders.replaceLegacy(manager.listResources("shaders") { true }, manager, packs)
        assertEquals(setOf("top"), packs)
        assertEquals(mapOf("shaders/core/gui.vsh" to "vanilla", "shaders/core/gui.fsh" to "vanilla", "shaders/core/glint.vsh" to "mod"),
            files.entries.associate { it.key.path to it.value.sourcePackId() })
    }

    @Test
    fun `searches the packs only after a failure and while they are open`(@TempDir dir: Path) {
        val gui = "assets/minecraft/shaders/core/gui.vsh"
        val packs = listOf(
            pack(dir, "vanilla", gui to "layout(location = 0) in vec3 Position;"),
            pack(dir, "top", gui to "in vec3 Position;")
        )
        var searches = 0
        val manager = object : MultiPackResourceManager(PackType.CLIENT_RESOURCES, packs) {
            override fun listResources(directory: String, selector: ResourceManager.Selector): Map<Identifier, Resource> {
                searches++
                return super.listResources(directory, selector)
            }
        }
        val pipeline = Identifier.withDefaultNamespace("pipeline/gui")
        fun configs() = ShaderManager.Configs(mapOf(), mapOf(), mapOf())
        fun attached() = configs().also { LegacyCoreShaders.attach(it, manager, ::configs) }

        val open = attached()
        assertEquals("first", LegacyCoreShaders.retryFrontend(pipeline, "a", open, "first") { "fallback" })
        assertEquals(0, searches)
        assertEquals("fallback", LegacyCoreShaders.retryFrontend(pipeline, "b", open, null) { "fallback" })
        assertEquals(1, searches)

        val closed = attached()
        LegacyCoreShaders.packsClosed(manager)
        assertNull(LegacyCoreShaders.retryFrontend(pipeline, "a", closed, null) { "fallback" })
        assertEquals("fallback", LegacyCoreShaders.retryFrontend(pipeline, "c", open, null) { "fallback" })
        assertEquals(1, searches)
    }
    //?}
}
