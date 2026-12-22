package org.polyfrost.polydium.mixin.client.perf.polytone;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.function.LongConsumer;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

// Polytone checks every section of its light grid each frame. A slot is stale only when the grid origin or its column's chunk object changed, so checking the columns is enough
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.content.shaders.voxel.SectionGrid", remap = false)
public abstract class MixinPolytoneVoxelScan {
    @Shadow
    @Final
    protected int widthInSections;
    @Shadow
    private SectionPos originSection;

    @Unique
    private SectionPos polydium$cleanOrigin;
    @Unique
    private LevelChunk[] polydium$columns;

    @WrapMethod(method = "refillStaleSections", remap = false, require = 0, expect = 0)
    private int polydium$skipCleanScan(ClientLevel level, long budgetNanos, LongConsumer onFilled, Operation<Integer> original) {
        // The other grid, PaletteGrid, has more reasons to refill a slot
        if (!this.getClass().getName().endsWith(".FarLightGrid")) {
            return original.call(level, budgetNanos, onFilled);
        }

        int width = this.widthInSections;
        SectionPos origin = this.originSection;
        LevelChunk[] columns = this.polydium$columns;
        if (columns == null) {
            this.polydium$columns = columns = new LevelChunk[width * width];
        }

        boolean clean = origin.equals(this.polydium$cleanOrigin);
        ClientChunkCache chunks = level.getChunkSource();
        for (int x = 0, i = 0; x < width; x++) {
            for (int z = 0; z < width; z++, i++) {
                LevelChunk chunk = chunks.getChunkNow(origin.x() + x, origin.z() + z);
                if (columns[i] != chunk) {
                    columns[i] = chunk;
                    clean = false;
                }
            }
        }
        if (clean) {
            return 0;
        }

        int filled = original.call(level, budgetNanos, onFilled);
        // Zero means the scan reached the end and found nothing stale
        this.polydium$cleanOrigin = filled == 0 ? origin : null;
        return filled;
    }
}
