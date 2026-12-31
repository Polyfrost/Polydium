package org.polyfrost.polydium.mixin.client.compat.tcdcommons;

//? if >= 1.21.11 {
import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, priority = 1500)
public abstract class MixinTcdCommonsQuitEvent {
    @Shadow
    public @Nullable LocalPlayer player;

    @TargetHandler(mixin = "com.thecsdev.commonmc.client.mixin.events.MixinMinecraft", name = "onLocalPlayerQuit")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$skipQuitWithoutPlayer(Screen screen, CallbackInfo handlerCi, CallbackInfo ci) {
        if (player == null) {
            ci.cancel();
        }
    }
}
//?}
