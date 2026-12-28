package org.polyfrost.polydium.client.perf

import net.minecraft.world.phys.AABB

interface CullBoxMemo {
    fun `polydium$moveCullBox`(base: AABB, dx: Double, dy: Double, dz: Double): AABB {
        throw UnsupportedOperationException()
    }
}
