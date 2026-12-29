package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Locale;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {"net.irisshaders.iris.samplers.VulkanHeapLayout", "net.irisshaders.iris.vulkan.VulkanColorMipmaps"}, remap = false)
public class MixinIrisShaderSourceLocale {
    @AllowInjector.OriginalCall(reason = "Formats the same string with Locale.ROOT, which the original call cannot do")
    @WrapOperation(
            method = {"sourceSampler2D", "sources"},
            at = @At(value = "INVOKE", target = "Ljava/lang/String;formatted([Ljava/lang/Object;)Ljava/lang/String;"),
            require = 0
    )
    private static String polydium$formatWithRootLocale(String format, Object[] args, Operation<String> original) {
        return String.format(Locale.ROOT, format, args);
    }
}
//?}
