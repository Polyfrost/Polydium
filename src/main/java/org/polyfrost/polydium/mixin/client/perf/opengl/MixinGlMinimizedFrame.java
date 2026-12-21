package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.FramerateLimiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >= 26.4 {
import net.minecraft.client.resources.model.sprite.AtlasManager;
//?} else {
/*import net.minecraft.client.renderer.texture.TextureManager;
*///?}
import net.minecraft.util.Util;
import org.polyfrost.polydium.client.perf.GlMinimized;
import org.polyfrost.polydium.client.perf.GlStalledSubmit;
//? if < 26.3 {
/*import org.polyfrost.polydium.mixin.client.perf.WindowExclusiveFullscreenAccessor;
*///?}
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinGlMinimizedFrame {
    @Unique
    private static final Logger polydium$FRAME_LOGGER = LoggerFactory.getLogger("polydium/perf");

    @Unique
    private static final int polydium$MINIMIZED_FPS = 10;

    @Shadow
    @Final
    private Window window;

    @Shadow
    @Final
    private DeltaTracker.Timer deltaTracker;

    @Shadow
    @Final
    public Gui gui;

    @Shadow
    public ClientLevel level;

    @Unique
    private boolean polydium$frameSkipped;

    @Shadow
    public abstract boolean isGameLoadFinished();

    @Shadow
    private void pauseIfInactive() {
    }

    @Inject(method = "renderFrame", at = @At("HEAD"), cancellable = true)
    private void polydium$skipFrameWhileMinimized(boolean advanceGameTime, CallbackInfo ci) {
        if (!GlMinimized.WINDOWS)
            return;

        boolean skip = GlStalledSubmit.blocksFrame() || advanceGameTime && this.polydium$minimizedInGame();
        if (skip != this.polydium$frameSkipped) {
            this.polydium$frameSkipped = skip;
            polydium$FRAME_LOGGER.info(skip ? "Rendering paused, the fullscreen window is minimized" : "Rendering resumed");
        }

        if (!skip)
            return;

        ci.cancel();
        this.deltaTracker.advanceRealTime(Util.getMillis());
        this.pauseIfInactive();
        //? if >= 26.4 {
        this.gui.update(this.deltaTracker);
        //?} else {
        /*this.gui.update();
        *///?}
        if (advanceGameTime && this.level != null && this.isGameLoadFinished())
            this.level.update();

        FramerateLimiter.limitDisplayFPS(polydium$MINIMIZED_FPS);
    }

    //? if >= 26.4 {
    @WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/sprite/AtlasManager;tick()V"))
    private void polydium$skipTextureTickWhileMinimized(AtlasManager manager, Operation<Void> original) {
    //?} else {
    /*@WrapOperation(method = "runTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/texture/TextureManager;tick()V"))
    private void polydium$skipTextureTickWhileMinimized(TextureManager manager, Operation<Void> original) {
    *///?}
        if (!this.polydium$frameSkipped)
            original.call(manager);
    }

    @Unique
    private boolean polydium$minimizedInGame() {
        return this.level != null
            && this.gui.overlay() == null
            && !(this.gui.screen() instanceof LevelLoadingScreen)
            && GlMinimized.isMinimized()
            //? if >= 26.3 {
            && this.window.isExclusiveFullscreen()
            //?} else {
            /*&& this.window.isFullscreen()
            && ((WindowExclusiveFullscreenAccessor) (Object) this.window).polydium$exclusiveFullscreen()
            *///?}
            && "OpenGL".equals(RenderSystem.getDevice().getDeviceInfo().backendName());
    }
}
//?}
