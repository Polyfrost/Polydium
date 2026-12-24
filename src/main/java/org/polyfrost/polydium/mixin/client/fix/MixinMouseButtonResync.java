package org.polyfrost.polydium.mixin.client.fix;

//? if >= 1.21.10 {
import net.minecraft.client.KeyMapping;
//?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Shadow;
*///?}
import org.polyfrost.polydium.client.fix.MouseButtonResync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if >= 1.21.10 {
@Mixin(KeyMapping.class)
public abstract class MixinMouseButtonResync {
    @Inject(method = "restoreToggleStatesOnScreenClosed", at = @At("HEAD"))
    private static void polydium$resyncMouseButtons(CallbackInfo ci) {
        MouseButtonResync.run();
    }
}
//?} else {
/*@Mixin(Minecraft.class)
public abstract class MixinMouseButtonResync {
    @Shadow
    public ClientLevel level;

    @Inject(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;grabMouse()V"))
    private void polydium$resyncMouseButtons(CallbackInfo ci) {
        if (this.level != null)
            MouseButtonResync.run();
    }
}
*///?}
