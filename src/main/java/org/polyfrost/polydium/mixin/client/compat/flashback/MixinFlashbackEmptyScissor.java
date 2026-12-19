package org.polyfrost.polydium.mixin.client.compat.flashback;

//? if >= 26.2 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.renderpearl.api.commands.RenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

// Flashback <= 0.43.6 only skips clip rects with clipMax < clipMin, so a zero-size rect reaches enableScissor, which throws.
@Pseudo
@Mixin(targets = "com.moulberry.flashback.editor.ui.CustomImGuiImplB3D", remap = false)
public class MixinFlashbackEmptyScissor {
    @WrapOperation(
        method = "renderDrawData",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;enableScissor(IIII)V"),
        remap = false, require = 0
    )
    private void polydium$skipEmptyScissor(RenderPass pass, int x, int y, int width, int height, Operation<Void> original, @Share("emptyClip") LocalBooleanRef emptyClip) {
        if (width <= 0 || height <= 0) {
            emptyClip.set(true);
            return;
        }
        original.call(pass, x, y, width, height);
    }

    @WrapOperation(
        method = "renderDrawData",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;drawIndexed(IIIII)V"),
        remap = false, require = 0
    )
    private void polydium$skipEmptyClipDraw(RenderPass pass, int indexCount, int instanceCount, int firstIndex, int baseVertex, int firstInstance, Operation<Void> original, @Share("emptyClip") LocalBooleanRef emptyClip) {
        if (emptyClip.get()) {
            emptyClip.set(false);
            return;
        }
        original.call(pass, indexCount, instanceCount, firstIndex, baseVertex, firstInstance);
    }
}
*///?}
