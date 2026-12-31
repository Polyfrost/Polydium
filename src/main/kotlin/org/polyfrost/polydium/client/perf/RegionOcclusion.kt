package org.polyfrost.polydium.client.perf

//? if sodium {
import net.caffeinemc.mods.sodium.client.render.chunk.terrain.TerrainRenderPass

interface RegionOcclusion {
    fun `polydium$getHiddenSections`(): LongArray

    fun `polydium$getTestedSections`(): LongArray

    fun `polydium$getSectionBounds`(): LongArray

    fun `polydium$getChangedAt`(): LongArray

    fun `polydium$getAnimatedBounds`(): IntArray

    fun `polydium$getTestedGeneration`(): Int

    fun `polydium$setTestedGeneration`(generation: Int)

    fun `polydium$getHiddenAfter`(): Long

    fun `polydium$setHiddenAfter`(captures: Long)

    fun `polydium$clearBatches`()

    fun `polydium$takeRefill`(pass: TerrainRenderPass): Boolean
}
//?}
