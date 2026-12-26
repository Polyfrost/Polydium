package org.polyfrost.polydium.client.perf

import net.minecraft.world.phys.Vec3

interface BlockEntityCenter {
    fun `polydium$center`(): Vec3? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setCenter`(center: Vec3) {
        throw UnsupportedOperationException()
    }
}
