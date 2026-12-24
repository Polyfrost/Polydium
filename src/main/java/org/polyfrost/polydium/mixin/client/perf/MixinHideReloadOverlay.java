package org.polyfrost.polydium.mixin.client.perf;

import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
//? if >= 26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.packs.resources.ReloadInstance;
//? if < 26.4 {
/*import net.minecraft.util.Mth;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.Optional;
import java.util.function.Consumer;

@Mixin(LoadingOverlay.class)
public abstract class MixinHideReloadOverlay implements HiddenReloadOverlay {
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

    //? if < 26.4 {
    /*@Shadow
    private float currentProgress;
    *///?}

    //? if >= 26.1 {
    @Shadow
    private void extractProgressBar(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, float fade) {
    }
    //?} else {
    /*@Shadow
    private void drawProgressBar(GuiGraphics graphics, int x0, int y0, int x1, int y1, float fade) {
    }
    *///?}

    @WrapMethod(method = /*? if >= 26.1 {*/"extractRenderState"/*?} else {*//*"render"*//*?}*/)
    private void polydium$skipReloadRender(/*? if >= 26.1 {*/GuiGraphicsExtractor/*?} else {*//*GuiGraphics*//*?}*/ graphics/*? if < 26.4 {*//*, int mouseX, int mouseY, float partialTick*//*?}*/, Operation<Void> original) {
        if (!this.polydium$isHidden()) {
            original.call(graphics/*? if < 26.4 {*//*, mouseX, mouseY, partialTick*//*?}*/);
            return;
        }
        if (this.polydium$screen() != null) {
            this.polydium$screen()./*? if >= 26.1 {*/extractRenderStateWithTooltipAndSubtitles/*?} else if >= 1.21.10 {*//*renderWithTooltipAndSubtitles*//*?} else {*//*renderWithTooltip*//*?}*/(graphics/*? if < 26.4 {*//*, mouseX, mouseY, partialTick*//*?}*/);
        }
        this.polydium$drawProgressBar(graphics);
        if (this.reload.isDone()) {
            this.polydium$finishReload();
        }
    }

    @Unique
    private boolean polydium$isHidden() {
        return PolydiumToggles.hideReloadOverlay && this.fadeIn && this.polydium$isShown()
                && (this.minecraft.level != null || this.polydium$screen() != null);
    }

    @Unique
    private void polydium$finishReload() {
        if (this.fadeOutStart == -1L) {
            try {
                this.reload.checkExceptions();
                this.onFinish.accept(Optional.empty());
            } catch (Throwable t) {
                this.onFinish.accept(Optional.of(t));
            }
            if (this.polydium$screen() != null) {
                Window window = this.minecraft.getWindow();
                this.polydium$screen().resize(/*? if < 1.21.11 {*//*this.minecraft, *//*?}*/window.getGuiScaledWidth(), window.getGuiScaledHeight());
            }
        }
        this.polydium$closeOverlay();
    }

    @Override
    public boolean polydium$passesInput() {
        return PolydiumToggles.hideReloadOverlay && this.fadeIn && this.fadeOutStart == -1L
                && (this.minecraft.level != null || this.polydium$screen() != null);
    }

    @Override
    public void polydium$finishBeforeNextFrame() {
        if (!this.polydium$isHidden() || this.reload.isDone()) return;
        // Listeners may hop threads between apply steps, so an empty task queue does not mean the reload is done.
        // Queued instead of run here because the reload can't move on until the atlas upload returns.
        this.minecraft./*? if >= 1.21.4 {*/schedule/*?} else {*//*tell*//*?}*/(() -> {
            this.minecraft.managedBlock(this.reload::isDone);
            if (this.polydium$isHidden()) {
                this.polydium$finishReload();
            }
        });
    }

    @Unique
    private void polydium$drawProgressBar(/*? if >= 26.1 {*/GuiGraphicsExtractor/*?} else {*//*GuiGraphics*//*?}*/ graphics) {
        //? if < 26.4 {
        /*this.currentProgress = Mth.clamp(this.currentProgress * 0.95F + this.reload.getActualProgress() * 0.050000012F, 0.0F, 1.0F);
        *///?}
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        int halfWidth = (int) (Math.min(width * 0.75, height) * 0.5);
        int barY = (int) (height * 0.8325);
        //? if >= 1.21.8
        graphics.nextStratum();
        //? if < 1.21.8 {
        /*graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 600.0F);
        *///?}
        //? if >= 26.1 {
        this.extractProgressBar(graphics, width / 2 - halfWidth, barY - 5, width / 2 + halfWidth, barY + 5, 1.0F);
        //?} else {
        /*this.drawProgressBar(graphics, width / 2 - halfWidth, barY - 5, width / 2 + halfWidth, barY + 5, 1.0F);
        *///?}
        //? if < 1.21.8 {
        /*graphics.pose().popPose();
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
    private boolean polydium$isShown() {
        //? if >= 26.2 {
        return this.minecraft.gui.overlay() == (Object) this;
        //?} else {
        /*return this.minecraft.getOverlay() == (Object) this;
        *///?}
    }

    @Unique
    private void polydium$closeOverlay() {
        if (!this.polydium$isShown()) return;
        //? if >= 26.2 {
        this.minecraft.gui.setOverlay(null);
        //?} else {
        /*this.minecraft.setOverlay(null);
        *///?}
    }
}
//?}
