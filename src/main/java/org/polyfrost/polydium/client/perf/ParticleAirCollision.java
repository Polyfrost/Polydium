package org.polyfrost.polydium.client.perf;

//? if >= 1.21.1 {
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.lang.invoke.VarHandle;
import java.util.ArrayList;
import java.util.List;

public final class ParticleAirCollision {
    private static final double EPSILON = 1.0E-7;
    private static final int TYPE_FACE = 1;
    private static final int TYPE_EDGE = 2;
    private static final int TYPE_CORNER = 3;

    private ParticleAirCollision() {
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static Vec3 collide(Level level, CollisionContext context, AABB box, Vec3 movement, Memo memo) {
        //? if < 26.4 {
        /*if (level.isDebug())
            return null;
        *///?}
        double dx = movement.x, dy = movement.y, dz = movement.z;
        int minX = Mth.floor(box.minX + Math.min(dx, 0.0) - EPSILON) - 1;
        int maxX = Mth.floor(box.maxX + Math.max(dx, 0.0) + EPSILON) + 1;
        int minY = Mth.floor(box.minY + Math.min(dy, 0.0) - EPSILON) - 1;
        int maxY = Mth.floor(box.maxY + Math.max(dy, 0.0) + EPSILON) + 1;
        int minZ = Mth.floor(box.minZ + Math.min(dz, 0.0) - EPSILON) - 1;
        int maxZ = Mth.floor(box.maxZ + Math.max(dz, 0.0) + EPSILON) + 1;
        ClientChunkCache clientChunks = level instanceof ClientLevel clientLevel ? clientLevel.getChunkSource() : null;
        if (memo != null && memo.matches(minX, minY, minZ, maxX, maxY, maxZ))
            return movement;
        LevelChunkSection only = null;
        PalettedContainer<BlockState> onlyStates = null;
        int onlyVersion = 0;
        boolean memoizable = memo != null && clientChunks != null;
        BlockPos.MutableBlockPos pos = null;
        AABB swept = null;
        VoxelShape sweptShape = null;
        List<VoxelShape> shapes = null;

        int maxChunkX = SectionPos.blockToSectionCoord(maxX);
        int maxChunkZ = SectionPos.blockToSectionCoord(maxZ);
        for (int chunkX = SectionPos.blockToSectionCoord(minX); chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = SectionPos.blockToSectionCoord(minZ); chunkZ <= maxChunkZ; chunkZ++) {
                BlockGetter getter = chunkAt(level, clientChunks, chunkX, chunkZ);
                if (getter == null) {
                    memoizable = false;
                    continue;
                }
                if (!(getter instanceof ChunkAccess chunk))
                    return null;

                int fromX = Math.max(minX, chunkX << 4), toX = Math.min(maxX, (chunkX << 4) + 15);
                int fromZ = Math.max(minZ, chunkZ << 4), toZ = Math.min(maxZ, (chunkZ << 4) + 15);
                //? if >= 1.21.4 {
                int bottom = Math.max(minY, chunk.getMinY());
                int top = Math.min(maxY, chunk.getMaxY());
                //?} else {
                /*int bottom = Math.max(minY, chunk.getMinBuildHeight());
                int top = Math.min(maxY, chunk.getMaxBuildHeight() - 1);
                *///?}
                LevelChunkSection[] sections = chunk.getSections();
                int maxSectionY = SectionPos.blockToSectionCoord(top);
                for (int sectionY = SectionPos.blockToSectionCoord(bottom); sectionY <= maxSectionY; sectionY++) {
                    LevelChunkSection section = sections[chunk.getSectionIndexFromSectionY(sectionY)];
                    if (only != null)
                        memoizable = false;
                    only = section;
                    onlyStates = section.getStates();
                    onlyVersion = version(onlyStates);
                    if (section.hasOnlyAir())
                        continue;

                    int inset = mayReachNeighborCells(onlyStates, onlyVersion, section) ? 0 : 1;
                    int fromY = Math.max(Math.max(bottom, minY + inset), sectionY << 4);
                    int toY = Math.min(Math.min(top, maxY - inset), (sectionY << 4) + 15);
                    int insetToZ = Math.min(toZ, maxZ - inset);
                    int insetToX = Math.min(toX, maxX - inset);
                    for (int y = fromY; y <= toY; y++) {
                        int yFaces = y == minY || y == maxY ? 1 : 0;
                        for (int z = Math.max(fromZ, minZ + inset); z <= insetToZ; z++) {
                            int yzFaces = yFaces + (z == minZ || z == maxZ ? 1 : 0);
                            for (int x = Math.max(fromX, minX + inset); x <= insetToX; x++) {
                                int type = yzFaces + (x == minX || x == maxX ? 1 : 0);
                                if (type == TYPE_CORNER)
                                    continue;
                                BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                                if (state.isAir() || (type == TYPE_FACE && !state.hasLargeCollisionShape()) || (type == TYPE_EDGE && !state.is(Blocks.MOVING_PISTON)))
                                    continue;
                                if (pos == null) {
                                    pos = new BlockPos.MutableBlockPos();
                                    swept = box.expandTowards(movement);
                                }
                                pos.set(x, y, z);
                                //? if >= 26.2 {
                                VoxelShape shape = context.getCollisionShape(state, level, pos);
                                //?} else {
                                /*VoxelShape shape = state.getCollisionShape(level, pos, context);
                                *///?}
                                if (!mayCollide(shape, swept, x, y, z))
                                    continue;
                                boolean full = shape == Shapes.block();
                                shape = shape.move(x, y, z);
                                if (!full) {
                                    if (sweptShape == null)
                                        sweptShape = Shapes.create(swept);
                                    if (!Shapes.joinIsNotEmpty(shape, sweptShape, BooleanOp.AND))
                                        continue;
                                }
                                if (shapes == null)
                                    shapes = new ArrayList<>(4);
                                shapes.add(shape);
                            }
                        }
                    }
                }
            }
        }
        if (shapes != null)
            return Entity.collideWithShapes(movement, box, shapes);
        if (memoizable && only != null && pos == null && onlyVersion >= 0)
            memo.remember(only, onlyStates, onlyVersion, minX, minY, minZ, maxX, maxY, maxZ);
        return movement;
    }

    private static BlockGetter chunkAt(Level level, ClientChunkCache clientChunks, int chunkX, int chunkZ) {
        return clientChunks != null ? clientChunks.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false) : level.getChunkForCollisions(chunkX, chunkZ);
    }

    public static final class Memo {
        private LevelChunkSection section;
        private PalettedContainer<BlockState> states;
        private int version, minX, minY, minZ, maxX, maxY, maxZ;

        @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
        boolean matches(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            return this.section != null
                    && this.minX == minX && this.minY == minY && this.minZ == minZ
                    && this.maxX == maxX && this.maxY == maxY && this.maxZ == maxZ
                    && this.section.getStates() == this.states && version(this.states) == this.version;
        }

        void remember(LevelChunkSection section, PalettedContainer<BlockState> states, int version, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
            this.section = section;
            this.states = states;
            this.version = version;
            this.minX = minX;
            this.minY = minY;
            this.minZ = minZ;
            this.maxX = maxX;
            this.maxY = maxY;
            this.maxZ = maxZ;
        }
    }

    public static void detach(LevelChunk chunk) {
        for (LevelChunkSection section : chunk.getSections())
            ((Reach) section.getStates()).polydium$detachPaletteVersion();
    }

    private static int version(PalettedContainer<BlockState> states) {
        int version = ((Reach) states).polydium$paletteVersion();
        VarHandle.acquireFence();
        return version;
    }

    public interface Reach {
        default int polydium$paletteVersion() {
            throw new UnsupportedOperationException();
        }

        default void polydium$bumpPaletteVersion() {
            throw new UnsupportedOperationException();
        }

        default void polydium$detachPaletteVersion() {
            throw new UnsupportedOperationException();
        }

        default int polydium$reachCode() {
            throw new UnsupportedOperationException();
        }

        default void polydium$setReachCode(int code) {
            throw new UnsupportedOperationException();
        }
    }

    private static boolean mayReachNeighborCells(PalettedContainer<BlockState> states, int paletteVersion, LevelChunkSection section) {
        Reach reach = (Reach) states;
        int version = paletteVersion & 0x3FFFFFFF;
        int code = reach.polydium$reachCode();
        if (code >>> 1 == version)
            return (code & 1) != 0;
        boolean reaches = section.maybeHas(ParticleAirCollision::reachesNeighborCells);
        reach.polydium$setReachCode(version << 1 | (reaches ? 1 : 0));
        return reaches;
    }

    private static boolean reachesNeighborCells(BlockState state) {
        return state.hasLargeCollisionShape() || state.is(Blocks.MOVING_PISTON);
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    private static boolean mayCollide(VoxelShape shape, AABB box, int x, int y, int z) {
        if (shape == Shapes.block())
            return box.intersects(x, y, z, x + 1.0, y + 1.0, z + 1.0);
        return !shape.isEmpty()
                && shape.min(Direction.Axis.X) + x < box.maxX && shape.max(Direction.Axis.X) + x > box.minX
                && shape.min(Direction.Axis.Y) + y < box.maxY && shape.max(Direction.Axis.Y) + y > box.minY
                && shape.min(Direction.Axis.Z) + z < box.maxZ && shape.max(Direction.Axis.Z) + z > box.minZ;
    }
}
//?}
