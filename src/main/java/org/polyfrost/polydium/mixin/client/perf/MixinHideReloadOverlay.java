package org.polyfrost.polydium.mixin.client.perf;

import org.polyfrost.polydium.client.PolydiumToggles;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import /*? if >= 1.21.11 {*/net.minecraft.util/*?} else {*//*net.minecraft*//*?}*/.Util;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ReloadInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.function.Consumer;

@Mixin(LoadingOverlay.class)
public abstract class MixinHideReloadOverlay {
    @Shadow
    @Final
    private boolean fadeIn;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private ReloadInstance reload;

    @Shadow
    @Final
    private Consumer<Optional<Throwable>> onFinish;

    @Shadow
    private long fadeOutStart;

    @WrapMethod(method = /*? if >= 26.1 {*/"extractRenderState"/*?} else {*//*"render"*//*?}*/)
    private void polydium$skipReloadRender(/*? if >= 26.1 {*/GuiGraphicsExtractor/*?} else {*//*GuiGraphics*//*?}*/ graphics, int mouseX, int mouseY, float partialTick, Operation<Void> original) {
        if (!PolydiumToggles.hideReloadOverlay || !this.fadeIn) {
            original.call(graphics, mouseX, mouseY, partialTick);
            return;
        }
        if (this.minecraft.level == null && this.polydium$screen() == null) {
            original.call(graphics, mouseX, mouseY, partialTick);
            return;
        }
        if (this.fadeOutStart != -1L) {
            this.polydium$closeOverlay();
        } else if (this.reload.isDone()) {
            // Completion may open a world and render recursively while waiting for this overlay to disappear.
            this.fadeOutStart = Util.getMillis();
            this.polydium$closeOverlay();
            Optional<Throwable> error;
            try {
                this.reload.checkExceptions();
                error = Optional.empty();
            } catch (Throwable t) {
                error = Optional.of(t);
            }
            this.onFinish.accept(error);
            if (this.polydium$screen() != null) {
                Window window = this.minecraft.getWindow();
                this.polydium$screen().init(/*? if < 1.21.11 {*//*this.minecraft, *//*?}*/window.getGuiScaledWidth(), window.getGuiScaledHeight());
            }
        }
        if (this.polydium$screen() != null) {
            this.polydium$screen()./*? if >= 26.1 {*/extractRenderStateWithTooltipAndSubtitles/*?} else if >= 1.21.10 {*//*renderWithTooltipAndSubtitles*//*?} else {*//*renderWithTooltip*//*?}*/(graphics, mouseX, mouseY, partialTick);
        }
    }

    @WrapOperation(method = /*? if >= 1.21.10 {*/"tick"/*?} else {*//*"render"*//*?}*/, at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"), require = 1)
    private void polydium$completeOriginalReload(Consumer<?> consumer, Object result, Operation<Void> original) {
        if (PolydiumToggles.hideReloadOverlay && consumer == this.onFinish && this.polydium$isCurrentOverlay()) {
            // The original path also calls completion before publishing its fade-out state.
            this.fadeOutStart = Util.getMillis();
            this.polydium$closeOverlay();
        }
        original.call(consumer, result);
    }

    @Unique
    private boolean polydium$isCurrentOverlay() {
        //? if >= 26.2 {
        return this.minecraft.gui.overlay() == (Object) this;
        //?} else {
        /*return this.minecraft.getOverlay() == (Object) this;
        *///?}
    }

    @Unique
    private Screen polydium$screen() {
        //? if >= 26.2 {
        return this.minecraft.gui.screen();
        //?} else {
        /*return this.minecraft.screen;
        *///?}
    }

    @Unique
    private void polydium$closeOverlay() {
        //? if >= 26.2 {
        if (this.polydium$isCurrentOverlay()) {
            this.minecraft.gui.setOverlay(null);
        }
        //?} else {
        /*if (this.polydium$isCurrentOverlay()) {
            this.minecraft.setOverlay(null);
        }
        *///?}
    }
}
//?}
