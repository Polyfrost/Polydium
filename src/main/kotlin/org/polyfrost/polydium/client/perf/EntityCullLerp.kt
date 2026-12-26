package org.polyfrost.polydium.client.perf

//? if < 26.3 {
/*import net.minecraft.util.Mth
import net.minecraft.world.entity.Entity
import net.minecraft.world.phys.AABB

object EntityCullLerp {
    @JvmField var partialTick: Float = Float.NaN

    @JvmStatic fun begin(partialTicks: Float) {
        partialTick = partialTicks
    }

    @JvmStatic fun end() {
        partialTick = Float.NaN
    }

    @JvmStatic fun lerp(entity: Entity, box: AABB): AABB {
        val partialTicks = partialTick
        if (java.lang.Float.isNaN(partialTicks) || (entity.xOld == entity.x && entity.yOld == entity.y && entity.zOld == entity.z)) {
            return box
        }
        return (entity).`polydium$moveCullBox`(box,
                Mth.lerp(partialTicks.toDouble(), entity.xOld, entity.x) - entity.x,
                Mth.lerp(partialTicks.toDouble(), entity.yOld, entity.y) - entity.y,
                Mth.lerp(partialTicks.toDouble(), entity.zOld, entity.z) - entity.z
        )
    }
}
*///?}
