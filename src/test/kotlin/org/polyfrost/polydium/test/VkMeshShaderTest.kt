package org.polyfrost.polydium.test

//? if >= 1.21.11 {
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.mesh.ShaderCompiler

class VkMeshShaderTest {
    private val stages = mapOf(
        "terrain.task" to ShaderCompiler.KIND_TASK,
        "terrain.mesh" to ShaderCompiler.KIND_MESH,
        "terrain.frag" to ShaderCompiler.KIND_FRAGMENT,
        "section_raster.task" to ShaderCompiler.KIND_TASK,
        "section_raster.mesh" to ShaderCompiler.KIND_MESH,
        "section_raster.frag" to ShaderCompiler.KIND_FRAGMENT,
        "compact.comp" to ShaderCompiler.KIND_COMPUTE,
    )

    @Test
    fun `vulkan mesh shaders compile`() {
        val base = listOf(listOf(), listOf("RENDER_FOG", "CULL_DEGENERATE_TRIANGLES"), listOf("SODIUM_OCCLUSION"), listOf("TERRAIN_BUFFERS 8", "QUADS_PER_BUFFER 23488102u"),
            listOf("MAX_MESH_GROUPS_X 8192u", "MAX_MESH_GROUPS_Y 1u", "MAX_MESH_GROUPS_TOTAL 8192u", "LOW_ALPHA_CUTOFF 0.1"))
        val outputs = listOf(listOf(), listOf("LOCAL_PRIMITIVE_OUTPUT"), listOf("LOCAL_VERTEX_OUTPUT", "COHERENT_TASK_READS"))
        val sizes = listOf(16, 32, 64).flatMap { task -> listOf(32, 64, 128).flatMap { mesh -> outputs.flatMap { output -> listOf(1, 8, 26).map { buffers ->
            output + listOfNotNull("TASK_SECTIONS $task", "MESH_INVOCATIONS $mesh", "CULL_DEGENERATE_TRIANGLES".takeIf { mesh == 64 },
                "TERRAIN_BUFFERS $buffers", "QUADS_PER_BUFFER ${if (buffers == 1) "0xFFFFFFFFu" else "23488102u"}")
        } } } }
        for (defines in base + sizes) {
            for ((name, kind) in stages) {
                ShaderCompiler.compileToModule(null, "$name $defines", ShaderCompiler.preprocess("polydium", "mesh/vk/$name", defines), kind)
            }
        }
    }
}
//?}
