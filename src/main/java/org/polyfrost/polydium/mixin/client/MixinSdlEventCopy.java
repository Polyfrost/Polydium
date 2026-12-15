package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.SDLEventHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_MouseMotionEvent;
//? if >= 26.4
import org.lwjgl.sdl.SDL_MouseWheelEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SDLEventHandler.class)
public abstract class MixinSdlEventCopy {
    @Shadow
    private static long getWindowHandle(SDL_Event event) {
        throw new AssertionError();
    }

    @WrapOperation(method = "handleMouseMotionEvent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;execute(Ljava/lang/Runnable;)V"))
    private void polydium$copyMotion(Minecraft minecraft, Runnable task, Operation<Void> original, @Local SDL_MouseMotionEvent motion, @Local long window) {
        double x = motion.x();
        double y = motion.y();
        double xrel = motion.xrel();
        double yrel = motion.yrel();
        original.call(minecraft, (Runnable) () -> minecraft.mouseHandler.onMove(window, x, y, xrel, yrel));
    }

    //? if >= 26.4 {
    @WrapOperation(method = "handleMouseWheelEvent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;execute(Ljava/lang/Runnable;)V"))
    private void polydium$copyWheel(Minecraft minecraft, Runnable task, Operation<Void> original, @Local SDL_MouseWheelEvent wheel, @Local long window) {
        double x = wheel.x();
        double y = wheel.y();
        original.call(minecraft, (Runnable) () -> minecraft.mouseHandler.onScroll(window, x, y));
    }
    //?}

    @WrapOperation(method = "handleKeyEvent", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;execute(Ljava/lang/Runnable;)V"))
    private void polydium$copyKeyWindow(Minecraft minecraft, Runnable task, Operation<Void> original, @Local(argsOnly = true) SDL_Event event, @Local /*? if >= 26.4 {*/Integer/*?} else {*//*int*//*?}*/ action, @Local KeyEvent key) {
        long window = getWindowHandle(event);
        original.call(minecraft, (Runnable) () -> minecraft.keyboardHandler.keyPress(window, action, key));
    }
}
//?}
