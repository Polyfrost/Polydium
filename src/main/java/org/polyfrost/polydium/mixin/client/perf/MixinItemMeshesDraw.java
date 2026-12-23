package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.StagedVertexBuffer;
import org.polyfrost.polydium.client.perf.ItemMeshFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(StagedVertexBuffer.Draw.class)
public abstract class MixinItemMeshesDraw implements ItemMeshFrame.Draw {
    @Unique
    private ItemMeshFrame.Batch polydium$firstItemBatch;

    @Override
    public ItemMeshFrame.Batch polydium$itemBatch() {
        return this.polydium$firstItemBatch;
    }

    @Override
    public void polydium$setItemBatch(ItemMeshFrame.Batch first) {
        this.polydium$firstItemBatch = first;
    }
}
//?}
