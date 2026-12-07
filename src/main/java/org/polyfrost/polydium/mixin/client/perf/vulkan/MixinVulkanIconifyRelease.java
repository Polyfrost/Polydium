package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.Window;
//? if >= 26.2 {
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.PresentThread;
//?} else
/*import org.polyfrost.polydium.vulkan.VulkanDevice;*/
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public class MixinVulkanIconifyRelease {
    //? if >= 26.3 {
    @Inject(method = "onIconified", at = @At("TAIL"))
    private void polydium$releaseSwapchainOnIconify(boolean iconified, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "onIconify", at = @At("TAIL"))
    private void polydium$releaseSwapchainOnIconify(long handle, boolean iconified, CallbackInfo ci) {
    *///?}
        //? if >= 26.2 {
        if (Minecraft.getInstance() instanceof PresentThread.IconifyRelease release)
            release.polydium$onWindowIconified(iconified);
        //?} else {
        /*if (VulkanDevice.active != null)
            VulkanDevice.active.onWindowIconified(iconified);
        *///?}
    }
}
//?}
