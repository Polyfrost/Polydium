package org.polyfrost.polydium.client.perf

import net.minecraft.world.level.BaseSpawner
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.ChestBlockEntity
import net.minecraft.world.level.block.entity.ChestLidController
import net.minecraft.world.level.block.entity.EnderChestBlockEntity
import net.minecraft.world.level.block.entity.SpawnerBlockEntity
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity
import org.polyfrost.polydium.client.PolydiumToggles
import org.polyfrost.polydium.compat.Mods

object IdleBlockEntityTicks {
    private val CHESTS = !Mods.loaded("lithium") && !Mods.loaded("obe")

    @JvmStatic fun isIdle(entity: BlockEntity): Boolean {
        if (!PolydiumToggles.idleBlockEntityTicks)
            return false
        val level = entity.level
        if (level == null || !level.isClientSide)
            return false

        val type = entity.javaClass
        if (type === SpawnerBlockEntity::class.java)
            return isStillAndAlone(level, entity, entity.uncheckedCast<SpawnerBlockEntity>().spawner)
        if (!CHESTS)
            return false
        if (type === ChestBlockEntity::class.java || type === TrappedChestBlockEntity::class.java)
            return isResting(entity.uncheckedCast<ChestBlockEntity>().chestLidController)
        if (type === EnderChestBlockEntity::class.java)
            return isResting(entity.uncheckedCast<EnderChestBlockEntity>().chestLidController)
        return false
    }

    @JvmStatic private fun isResting(lid: ChestLidController): Boolean {
        val openness = lid.openness
        val moving = if (lid.shouldBeOpen) openness < 1.0F else openness > 0.0F
        return !moving && lid.oOpenness.toRawBits() == openness.toRawBits()
    }

    @JvmStatic private fun isStillAndAlone(level: Level, entity: BlockEntity, spawner: BaseSpawner): Boolean {
        return spawner.oSpin.toRawBits() == spawner.spin.toRawBits()
            && !spawner.isNearPlayer(level, entity.blockPos)
    }
}
