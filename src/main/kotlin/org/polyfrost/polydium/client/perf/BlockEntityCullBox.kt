package org.polyfrost.polydium.client.perf

import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.phys.AABB

import java.util.concurrent.atomic.AtomicInteger

interface BlockEntityCullBox {
    fun `polydium$storedCullBox`(): AABB? {
        throw UnsupportedOperationException()
    }

    fun `polydium$cullBoxEpoch`(): Int {
        throw UnsupportedOperationException()
    }

    fun `polydium$setCullBox`(box: AABB?, rendererEpoch: Int) {
        throw UnsupportedOperationException()
    }

    fun `polydium$cullBox`(rendererEpoch: Int): AABB? = if (rendererEpoch == this.`polydium$cullBoxEpoch`()) this.`polydium$storedCullBox`() else null
}

object BlockEntityCullBoxes {
    @JvmField val RENDERER_EPOCH = AtomicInteger(1)

    @JvmField val FIXED_BOUNDS: ClassValue<Boolean> = object : ClassValue<Boolean>() {
        override fun computeValue(renderer: Class<*>): Boolean {
            try {
                return renderer.getMethod("getRenderBoundingBox", BlockEntity::class.java).declaringClass.name == "dev.tr7zw.entityculling.BlockEntityRenderFabricExtension"
            } catch (ignored: NoSuchMethodException) {
                return true
            } catch (ignored: LinkageError) {
                return false
            }
        }
    }

    @JvmStatic fun fixedBounds(renderer: Class<*>): Boolean = FIXED_BOUNDS.get(renderer)
}
