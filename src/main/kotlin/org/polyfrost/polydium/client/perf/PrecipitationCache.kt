package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Holder
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.chunk.LevelChunk
import net.minecraft.world.level.chunk.LevelChunkSection
import net.minecraft.world.level.chunk.PalettedContainerRO
import org.polyfrost.polydium.compat.Mods

interface PrecipitationCacheAccess {
    fun `polydium$precipitationCache`(): PrecipitationCache {
        throw UnsupportedOperationException()
    }
}

class PrecipitationCache {
    private val biomes = Long2ObjectOpenHashMap<Holder<Biome>>()
    private val sections = Long2ObjectOpenHashMap<Array<Holder<Biome>?>>()
    private val columns = Long2ObjectOpenHashMap<PrecipitationColumn>()
    private var lastChunk = 0L
    private var lastSections: Array<Holder<Biome>?>? = null
    private var generation = 0

    fun biome(level: ClientLevel, pos: BlockPos, original: Operation<Holder<Biome>>): Holder<Biome> {
        var biome: Holder<Biome>? = this.uniformBiome(level, pos)
        if (biome != null) {
            return biome
        }
        val key = pos.asLong()
        biome = this.biomes[key]
        if (biome == null) {
            if (this.biomes.size >= LIMIT) {
                this.biomes.clear()
            }
            biome = original.call(level, pos)
            this.biomes.put(key, biome)
        }
        return biome
    }

    private fun uniformBiome(level: ClientLevel, pos: BlockPos): Holder<Biome>? {
        val quartX = PrecipitationColumns.quart(pos.x)
        val quartY = PrecipitationColumns.quart(pos.y)
        val quartZ = PrecipitationColumns.quart(pos.z)
        val minQuartY = level./*? if >= 1.21.4 {*/minY/*?} else {*//*minBuildHeight*//*?}*/ shr 2
        var result: Holder<Biome>? = null
        for (corner in 0 until 4) {
            val chunk = this.sections(level, (quartX + (corner and 1)) shr 2, (quartZ + (corner shr 1)) shr 2)
            if (chunk == null) {
                return null
            }
            for (y in quartY..quartY + 1) {
                val biome = chunk[PrecipitationColumns.section(y, minQuartY, chunk.size)]
                if (biome == null || (result != null && biome !== result)) {
                    return null
                }
                result = biome
            }
        }
        return result
    }

    private fun sections(level: ClientLevel, chunkX: Int, chunkZ: Int): Array<Holder<Biome>?>? {
        val key = PrecipitationColumns.key(chunkX, chunkZ)
        if (this.lastSections != null && this.lastChunk == key) {
            return this.lastSections
        }
        var result: Array<Holder<Biome>?>? = this.sections[key]
        if (result == null) {
            val chunk = level.chunkSource.getChunk(chunkX, chunkZ, false)
            if (chunk == null) {
                return null
            }
            val chunkSections = chunk.sections
            result = arrayOfNulls<Holder<Biome>>(chunkSections.size)
            for (i in result.indices) {
                val biomes = chunkSections[i].biomes
                val first = biomes.get(0, 0, 0)
                if (!biomes.maybeHas { biome -> biome !== first }) {
                    result[i] = first
                }
            }
            this.sections.put(key, result)
        }
        this.lastChunk = key
        this.lastSections = result
        return result
    }

    fun precipitation(biome: Biome, pos: BlockPos, seaLevel: Int, original: Operation<Biome.Precipitation>): Biome.Precipitation {
        if (SEASONAL) {
            return original.call(biome, pos/*? if >= 1.21.4 {*/, seaLevel/*?}*/)
        }
        val key = PrecipitationColumns.key(pos.x, pos.z)
        var column: PrecipitationColumn? = this.columns[key]
        if (column == null) {
            if (this.columns.size >= LIMIT) {
                this.columns.clear()
            }
            column = PrecipitationColumn()
            this.columns.put(key, column)
        }
        val cached = column.get(biome, seaLevel, pos.y)
        if (cached != PrecipitationColumn.UNKNOWN) {
            return VALUES[cached]
        }
        val precipitation = original.call(biome, pos/*? if >= 1.21.4 {*/, seaLevel/*?}*/)
        column.put(biome, seaLevel, pos.y, precipitation.ordinal, precipitation == Biome.Precipitation.SNOW)
        return precipitation
    }

    fun generation(): Int = this.generation

    fun clear() {
        this.biomes.clear()
        this.sections.clear()
        this.columns.clear()
        this.lastSections = null
        this.generation++
    }

    companion object {
        private const val LIMIT = 16384
        private val VALUES = Biome.Precipitation.values()
        private val SEASONAL = Mods.SERENE_SEASONS || Mods.loaded("seasons")
    }
}

object PrecipitationCaches {
    private var activeLevel: ClientLevel? = null

    @JvmStatic fun begin(level: ClientLevel?) {
        activeLevel = level
    }

    @JvmStatic fun activeLevel(): ClientLevel? = activeLevel
}
//?}
