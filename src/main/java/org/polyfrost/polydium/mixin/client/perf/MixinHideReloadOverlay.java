package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.HiddenReloadOverlay;

//? if >= 1.21.1 {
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
//? if >= 1.21.11 {
import net.minecraft.util.Util;
//?} else {
/*import net.minecraft.Util;
*///?}
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Optional;
import java.util.function.Consumer;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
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

    @Unique
    private static final long POLYDIUM_MAX_HOLD_MILLIS = 10_000L;

    @Unique
    private boolean polydium$holdRequested;

    @Unique
    private long polydium$holdUntil;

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

    @Inject(method = /*? if >= 26.1 {*/"extractRenderState"/*?} else {*//*"render"*//*?}*/, at = @At("HEAD"), cancellable = true)
    private void polydium$skipReloadRender(/*? if >= 26.1 {*/GuiGraphicsExtractor/*?} else {*//*GuiGraphics*//*?}*/ graphics/*? if < 26.4 {*//*, int mouseX, int mouseY, float partialTick*//*?}*/, CallbackInfo ci) {
        if (!this.polydium$isHidden()) {
            return;
        }
        ci.cancel();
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
    public boolean polydium$canHoldFrame() {
        return !this.polydium$holdRequested && this.minecraft.level != null && this.polydium$isHidden() && !this.reload.isDone();
    }

    /**
     * Chunk meshes point into the replaced block atlas until the reload ends and rebuilds them, so the last frame
     * stays on screen until then. The time limit starts at the first held frame, so the atlas upload does not use it up,
     * and keeps a reload step that waits for a new frame from freezing the game for good.
     */
    @SuppressWarnings("FutureReturnValueIgnored") // drawing the hidden overlay still ends the reload if this fails
    @Override
    public void polydium$holdFrame() {
        this.polydium$holdRequested = true;
        this.reload.done().whenCompleteAsync((result, error) -> {
            if (this.polydium$isHidden()) {
                this.polydium$finishReload();
            }
        }, this.minecraft);
    }

    @Override
    public boolean polydium$holdsFrame() {
        if (!this.polydium$holdRequested || !this.polydium$isHidden()) return false;
        long now = Util.getMillis();
        if (this.polydium$holdUntil == 0L) {
            this.polydium$holdUntil = now + POLYDIUM_MAX_HOLD_MILLIS;
        }
        return now < this.polydium$holdUntil;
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
    private @Nullable Screen polydium$screen() {
        //? if >= 26.2 {
        return this.minecraft.gui.screen();
        //?} else {
        /*return this.minecraft.screen;
        *///?}
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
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
