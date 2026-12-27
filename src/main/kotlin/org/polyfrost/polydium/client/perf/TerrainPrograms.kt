package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 && < 26.1 {
/*import net.caffeinemc.mods.sodium.client.gl.shader.GlProgram
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderInterface
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions

/^*
 * Keeps the terrain programs of a closed Sodium renderer for the next one, since linking them takes hundreds of
 * milliseconds on some drivers. Holds the programs of one renderer at most.
 ^/
object TerrainPrograms {
    class Linked(@JvmField val program: GlProgram<ChunkShaderInterface>, val vertexSource: String, val fragmentSource: String)

    private val parked = HashMap<ChunkShaderOptions, Linked>()

    /^* Hands over the parked program if it was linked from the same sources, and deletes it otherwise. ^/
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
