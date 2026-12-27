package org.polyfrost.polydium.client.perf

import net.minecraft.world.level.block.state.BlockState

object BlockStateCacheBatch {
    @JvmField var collecting = false
    private var pending: MutableList<BlockState> = ArrayList()

    @JvmStatic fun defer(state: BlockState) {
        pending.add(state)
    }

    @JvmStatic fun buildAll() {
        collecting = false
        val states = pending

        pending = ArrayList()
        val loader = Thread.currentThread().contextClassLoader
        states.parallelStream().forEach { state ->
            Thread.currentThread().contextClassLoader = loader
            state.initCache()
        }
    }
}
