package org.polyfrost.polydium.client.perf

//? if < 26.2 {
/*import net.caffeinemc.mods.sodium.client.gl.shader.GlProgram
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderInterface
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions

object TerrainPrograms {
    class Linked(@JvmField val program: GlProgram<ChunkShaderInterface>, val vertexSource: String, val fragmentSource: String)

    private val parked = HashMap<ChunkShaderOptions, Linked>()

    @JvmStatic
    fun take(options: ChunkShaderOptions, vertexSource: String, fragmentSource: String): Linked? {
        val linked = parked.remove(options) ?: return null
        if (linked.vertexSource == vertexSource && linked.fragmentSource == fragmentSource) return linked
        linked.program.delete()
        return null
    }

    @JvmStatic
    fun park(programs: Map<ChunkShaderOptions, Linked>) {
        parked.values.forEach { it.program.delete() }
        parked.clear()
        parked.putAll(programs)
    }
}
*///?}
