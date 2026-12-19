package org.polyfrost.polydium.client.perf;

import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;

// Ported from Argentum with permission from rdh
public final class BlockEntityLight {
    public interface Access {
        int polydium$cachedLight(int generation, BlockState state);

        void polydium$cacheLight(int generation, BlockState state, int light);
    }

    private static final int LIMIT = Integer.getInteger("polydium.blockEntityLightSections", 1 << 19);
    private static final int GROW_SLACK = 8;

    private static final Long2ObjectOpenHashMap<Column> COLUMNS = new Long2ObjectOpenHashMap<>();
    private static int sections;
    private static int counter;
    private static int floor;

    private BlockEntityLight() {
    }

    public static synchronized int generation(int blockX, int blockY, int blockZ) {
        Column column = COLUMNS.get(columnKey(blockX >> 4, blockZ >> 4));
        return Math.max(column == null ? 0 : column.get(blockY >> 4), floor);
    }

    public static void invalidateAround(int sectionX, int sectionY, int sectionZ) {
        invalidate(sectionX - 1, sectionY - 1, sectionZ - 1, sectionX + 1, sectionY + 1, sectionZ + 1);
    }

    public static synchronized void invalidate(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        if (sections > LIMIT) {
            clear();
        }
        if (minY > maxY) {
            return;
        }
        int generation = ++counter;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                long key = columnKey(x, z);
                Column column = COLUMNS.get(key);
                if (column == null) {
                    column = new Column();
                    COLUMNS.put(key, column);
                }
                sections += column.fill(minY, maxY, generation);
            }
        }
    }

    public static synchronized void forgetChunk(int chunkX, int chunkZ) {
        Column column = COLUMNS.remove(columnKey(chunkX, chunkZ));
        if (column != null) {
            sections -= column.generations.length;
        }
    }

    public static synchronized void clear() {
        COLUMNS.clear();
        COLUMNS.trim();
        sections = 0;
        floor = ++counter;
    }

    private static long columnKey(int sectionX, int sectionZ) {
        return (long) sectionX << 32 | (sectionZ & 0xFFFFFFFFL);
    }

    private static final class Column {
        private int minY;
        private int[] generations = new int[0];

        int get(int y) {
            int index = y - minY;
            return index >= 0 && index < generations.length ? generations[index] : 0;
        }

        int fill(int fromY, int toY, int generation) {
            int grown = 0;
            int maxY = minY + generations.length - 1;
            if (generations.length == 0) {
                minY = fromY;
                generations = new int[toY - fromY + 1];
                grown = generations.length;
            } else if (fromY < minY || toY > maxY) {
                int newMin = fromY < minY ? fromY - GROW_SLACK : minY;
                int newMax = toY > maxY ? toY + GROW_SLACK : maxY;
                int[] resized = new int[newMax - newMin + 1];
                System.arraycopy(generations, 0, resized, minY - newMin, generations.length);
                grown = resized.length - generations.length;
                minY = newMin;
                generations = resized;
            }
            Arrays.fill(generations, fromY - minY, toY - minY + 1, generation);
            return grown;
        }
    }

    public static int generation(BlockEntity blockEntity) {
        if (!usable(blockEntity)) {
            return -1;
        }
        BlockPos pos = blockEntity.getBlockPos();
        return generation(pos.getX(), pos.getY(), pos.getZ());
    }

    public static int cached(BlockEntity blockEntity) {
        return cached(blockEntity, generation(blockEntity));
    }

    public static int cached(BlockEntity blockEntity, int generation) {
        return generation == -1 ? -1 : ((Access) blockEntity).polydium$cachedLight(generation, blockEntity.getBlockState());
    }

    public static void store(BlockEntity blockEntity, int generation, int light) {
        if (generation != -1) {
            ((Access) blockEntity).polydium$cacheLight(generation, blockEntity.getBlockState(), light);
        }
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    private static boolean usable(BlockEntity blockEntity) {
        return blockEntity instanceof Access && blockEntity.getLevel() == Minecraft.getInstance().level && RenderSystem.isOnRenderThread();
    }
}
