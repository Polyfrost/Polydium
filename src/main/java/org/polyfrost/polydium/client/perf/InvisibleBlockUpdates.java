package org.polyfrost.polydium.client.perf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
//? if >= 26.1 {
import net.minecraft.client.color.block.BlockTintSource;
//?}
import net.minecraft.client.multiplayer.ClientLevel;
//? if >= 26.1 {
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.WeightedVariants;
//?} else if >= 1.21.11 {
/*import net.minecraft.client.renderer.block.model.SingleVariant;
import net.minecraft.client.resources.model.WeightedVariants;
*///?} else {
/*import net.minecraft.client.resources.model.SimpleBakedModel;
*///?}
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

//? if >= 26.1
import java.util.List;

public final class InvisibleBlockUpdates {
    private static final Direction[] DIRECTIONS = Direction.values();

    private InvisibleBlockUpdates() {
    }

    /**
     * Whether a section mesh built with {@code current} at {@code pos} is identical to one built with {@code old}.
     */
    public static boolean canSkip(ClientLevel level, BlockPos pos, BlockState old, BlockState current) {
        // Callers pass the same state twice to force a rebuild
        if (old == current || old.getBlock() != current.getBlock()) {
            return false;
        }
        if (old.getRenderShape() != RenderShape.MODEL || current.getRenderShape() != RenderShape.MODEL) {
            return false;
        }
        if (old.hasBlockEntity() || current.hasBlockEntity()) {
            return false;
        }
        // Iris writes a per-state block id into every vertex
        if (IrisShaders.packInUse()) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        return sameModel(minecraft.getModelManager(), old, current)
                && sameMeshInputs(level, pos, old, current)
                && sameNeighbourCulling(level, pos, old, current)
                && sameTint(minecraft.getBlockColors(), level, pos, old, current);
    }

    private static boolean sameModel(ModelManager models, BlockState old, BlockState current) {
        if (models.requiresRender(old, current)) {
            return false;
        }
        Object model = model(models, old);
        return model == model(models, current) && ignoresState(model);
    }

    private static Object model(ModelManager models, BlockState state) {
        //? if >= 26.1 {
        return models.getBlockStateModelSet().get(state);
        //?} else {
        /*return models.getBlockModelShaper().getBlockModel(state);
        *///?}
    }

    // A model class from another mod can read the state itself, even when all states share one instance
    private static boolean ignoresState(Object model) {
        //? if >= 1.21.11 {
        return model.getClass() == SingleVariant.class || model.getClass() == WeightedVariants.class;
        //?} else {
        /*return model.getClass() == SimpleBakedModel.class;
        *///?}
    }

    static boolean sameMeshInputs(BlockGetter level, BlockPos pos, BlockState old, BlockState current) {
        if (old.getLightEmission() != current.getLightEmission()
                || old.canOcclude() != current.canOcclude()
                || old.isSolid() != current.isSolid()
                || old.getSeed(pos) != current.getSeed(pos)
                || old.getShadeBrightness(level, pos) != current.getShadeBrightness(level, pos)
                || old.isCollisionShapeFullBlock(level, pos) != current.isCollisionShapeFullBlock(level, pos)) {
            return false;
        }
        //? if >= 26.2 {
        if (old.emissiveRendering() != current.emissiveRendering()) {
            return false;
        }
        //?} else {
        /*if (old.emissiveRendering(level, pos) != current.emissiveRendering(level, pos)) {
            return false;
        }
        *///?}
        //? if < 26.3 {
        /*if (old.isViewBlocking(level, pos) != current.isViewBlocking(level, pos)) {
            return false;
        }
        *///?}
        // Solid rendering and the face occlusion shapes are derived from the occlusion shape
        //? if >= 26.1 {
        return old.getLightDampening() == current.getLightDampening()
                && old.getOcclusionShape() == current.getOcclusionShape()
                && old.getOffset(pos).equals(current.getOffset(pos));
        //?} else if >= 1.21.11 {
        /*return old.getLightBlock() == current.getLightBlock()
                && old.getOcclusionShape() == current.getOcclusionShape()
                && old.getOffset(pos).equals(current.getOffset(pos));
        *///?} else {
        /*return old.getLightBlock(level, pos) == current.getLightBlock(level, pos)
                && old.getOcclusionShape(level, pos) == current.getOcclusionShape(level, pos)
                && old.getOffset(level, pos).equals(current.getOffset(level, pos));
        *///?}
    }

    private static boolean sameNeighbourCulling(BlockGetter level, BlockPos pos, BlockState old, BlockState current) {
        BlockPos.MutableBlockPos neighbourPos = new BlockPos.MutableBlockPos();
        for (Direction direction : DIRECTIONS) {
            BlockState neighbour = level.getBlockState(neighbourPos.setWithOffset(pos, direction));
            Direction opposite = direction.getOpposite();
            if (old.skipRendering(neighbour, direction) != current.skipRendering(neighbour, direction)
                    || neighbour.skipRendering(old, opposite) != neighbour.skipRendering(current, opposite)
                    // Leaf culling mods read this one
                    || old.isFaceSturdy(level, pos, direction) != current.isFaceSturdy(level, pos, direction)) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameTint(BlockColors colors, ClientLevel level, BlockPos pos, BlockState old, BlockState current) {
        //? if >= 26.1 {
        List<BlockTintSource> sources = colors.getTintSources(old);
        if (!sources.equals(colors.getTintSources(current))) {
            return false;
        }
        for (BlockTintSource source : sources) {
            if (source.colorInWorld(old, level, pos) != source.colorInWorld(current, level, pos)) {
                return false;
            }
        }
        //?} else {
        /*// shortcut: only the first 4 tint indices, raise it when a block model uses more
        for (int tintIndex = 0; tintIndex < 4; tintIndex++) {
            if (colors.getColor(old, level, pos, tintIndex) != colors.getColor(current, level, pos, tintIndex)) {
                return false;
            }
        }
        *///?}
        return true;
    }
}
