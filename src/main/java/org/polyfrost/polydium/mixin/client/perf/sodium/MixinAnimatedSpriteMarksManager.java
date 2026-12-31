package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.jspecify.annotations.Nullable;

import net.caffeinemc.mods.sodium.client.render.chunk.lists.SortedRenderLists;
import org.polyfrost.polydium.client.perf.SpriteMarkVersion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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
    @Inject(method = "tickVisibleRenders", at = @At("HEAD"), cancellable = true)
    private void polydium$skipRepeatedMarks(CallbackInfo ci) {
        long version = SpriteMarkVersion.current();
        if (this.renderLists == this.polydium$markedLists
                && version == this.polydium$markedVersion) {
            ci.cancel();
            return;
        }
        this.polydium$markedLists = this.renderLists;
        this.polydium$markedVersion = version;
    }
}
