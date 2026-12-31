package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.commands.RenderPassDescriptor;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import org.polyfrost.polydium.client.perf.IrisMixedSizes;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Supplier;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.backend.RenderBackend", remap = false)
public interface MixinIrisMixedSizeDescriptor {
    @AllowInjector.OriginalCall(reason = "Replaces the builder with one that accepts attachments of different sizes")
    @WrapOperation(method = "describeRenderPass", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPassDescriptor;builder(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout;)Lcom/mojang/renderpearl/api/commands/RenderPassDescriptor$Builder;"), require = 0)
    private static RenderPassDescriptor.Builder polydium$allowMixedSizes(Supplier<String> label, RenderPassLayout layout, Operation<RenderPassDescriptor.Builder> original) {
        return new IrisMixedSizes.DescriptorBuilder(label, layout);
    }
}
//?}
