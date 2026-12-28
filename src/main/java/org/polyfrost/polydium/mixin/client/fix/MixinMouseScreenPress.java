package org.polyfrost.polydium.mixin.client.fix;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
//? if >= 1.21.10
import net.minecraft.client.input.MouseButtonInfo;
import org.polyfrost.polydium.client.fix.MouseButtonResync;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = MouseHandler.class, priority = 500)
public abstract class MixinMouseScreenPress {
    @Shadow
    @Final
    private Minecraft minecraft;

    //? if >= 1.21.10 {
    @Inject(method = "onButton", at = @At("HEAD"))
    private void polydium$trackScreenPress(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
        int button = info.button();
    //?} else {
    /*@Inject(method = "onPress", at = @At("HEAD"))
    private void polydium$trackScreenPress(long window, int button, int action, int modifiers, CallbackInfo ci) {
    *///?}
        if (action == 1)
            MouseButtonResync.pressed(button, this.minecraft/*? if >= 26.2 {*/.gui.screen()/*?} else {*//*.screen*//*?}*/ != null);
    }
}
