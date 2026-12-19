package org.polyfrost.polydium.client.perf;

import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ChestLidController;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.compat.Mods;

public final class IdleBlockEntityTicks {
    private static final boolean CHESTS = !Mods.loaded("lithium") && !Mods.loaded("obe");

    private IdleBlockEntityTicks() {
    }

    public static boolean isIdle(BlockEntity entity) {
        if (!PolydiumToggles.idleBlockEntityTicks)
            return false;
        Level level = entity.getLevel();
        if (level == null || !level.isClientSide())
            return false;

        Class<?> type = entity.getClass();
        if (type == SpawnerBlockEntity.class)
            return isStillAndAlone(level, entity, ((SpawnerBlockEntity) entity).getSpawner());
        if (!CHESTS)
            return false;
        if (type == ChestBlockEntity.class || type == TrappedChestBlockEntity.class)
            return isResting(((ChestBlockEntity) entity).chestLidController);
        if (type == EnderChestBlockEntity.class)
            return isResting(((EnderChestBlockEntity) entity).chestLidController);
        return false;
    }

    private static boolean isResting(ChestLidController lid) {
        float openness = lid.openness;
        boolean moving = lid.shouldBeOpen ? openness < 1.0F : openness > 0.0F;
        return !moving && Float.floatToRawIntBits(lid.oOpenness) == Float.floatToRawIntBits(openness);
    }

    private static boolean isStillAndAlone(Level level, BlockEntity entity, BaseSpawner spawner) {
        return Double.doubleToRawLongBits(spawner.oSpin) == Double.doubleToRawLongBits(spawner.spin)
                && !spawner.isNearPlayer(level, entity.getBlockPos());
    }
}
