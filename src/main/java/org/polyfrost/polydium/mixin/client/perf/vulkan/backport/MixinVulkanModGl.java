package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.polyfrost.polydium.vulkan.VulkanActive;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.polyfrost.lint.annotations.AllowInjector;

// Devices that raw OpenGL can't be translated on have RawGl, which makes the calls do nothing; these routines need more than that
@Pseudo
@Mixin(targets = {
        "fudge.notenoughcrashes.utils.GlUtil",
        "me.cortex.voxy.client.VoxyClient"
}, remap = false)
public class MixinVulkanModGl {

    @AllowInjector.CancellableInject(reason = "Skips another mod's raw OpenGL code, which crashes where the backend can't translate it")
    @Inject(method = "resetState", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$skipGlReset(CallbackInfo ci) {
        if (VulkanActive.withoutOpenGl()) ci.cancel();
    }

    @AllowInjector.CancellableInject(reason = "Skips another mod's raw OpenGL code, which crashes where the backend can't translate it")
    @Inject(method = "initVoxyClient", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$skipVoxy(CallbackInfo ci) {
        if (!VulkanActive.withoutOpenGl()) return;
        LoggerFactory.getLogger("polydium/vulkan").warn("Voxy renders through OpenGL, which this GPU can't run on the Vulkan backend; disabled");
        ci.cancel();
    }
}
