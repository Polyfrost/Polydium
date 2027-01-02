package org.polyfrost.polydium.compat

import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.ChunkPos
import java.util.Optional
import java.util.concurrent.CompletableFuture

interface BobbyChunkStorage {
    fun `polydium$load`(pos: ChunkPos): CompletableFuture<Optional<CompoundTag>>
}
