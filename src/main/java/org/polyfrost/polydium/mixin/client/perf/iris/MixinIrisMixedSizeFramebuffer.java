package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.irisshaders.iris.targets.ColorAttachmentPlan;
import net.irisshaders.iris.targets.RenderFramebuffer;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.targets.RenderTargets", remap = false)
public class MixinIrisMixedSizeFramebuffer {
    // World passes are clipped to the area all their attachments share, so only closed targets are an error there
    @AllowInjector.OriginalCall(reason = "Skips a size check that world passes don't need, and still runs it for closed targets")
    @WrapOperation(method = "createMergedFramebuffer", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/targets/RenderFramebuffer;validateAttachments()V"), require = 0)
    private void polydium$allowMixedSizes(RenderFramebuffer framebuffer, Operation<Void> original, ColorAttachmentPlan plan, boolean world) {
        if (!world || Stream.concat(framebuffer.getColorViews().stream(), Stream.of(framebuffer.getDepthView()))
                .anyMatch(view -> view.isClosed() || view.texture().isClosed())) {
            original.call(framebuffer);
        }
    }
}
//?}
