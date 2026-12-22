package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import org.polyfrost.polydium.client.perf.SpriteMarkVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class MixinAnimatedSpriteMarksManager {
    @Shadow
    private SortedRenderLists renderLists;

    @Unique
    private @Nullable SortedRenderLists polydium$markedLists;
    @Unique
    private long polydium$markedVersion = -1L;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapMethod(method = "tickVisibleRenders")
    private void polydium$inline$skipRepeatedMarks(Operation<Void> original) {
        long version = SpriteMarkVersion.current();
        if (this.renderLists == this.polydium$markedLists
                && version == this.polydium$markedVersion) {
            return;
        }
        original.call();
        this.polydium$markedLists = this.renderLists;
        this.polydium$markedVersion = version;
    }
}
