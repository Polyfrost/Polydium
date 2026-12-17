package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.1 && < 26.3 {
/*import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.polyfrost.polydium.client.perf.GuiItemBake;
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * Keeps a texture beside the item atlas that holds, per pixel, the glint UV vanilla's foil would sample before
 * scrolling. Foil items draw their glint into it once, and {@link GuiItemGlint} scrolls it on top every frame.
 ^/
@Mixin(GuiItemAtlas.class)
public class MixinGuiItemGlintCaptureAtlas {
    @Shadow @Final private int textureSize;
    @Shadow @Final private int slotTextureSize;
    @Shadow @Final private GpuTexture texture;
    @Shadow @Final private GpuTexture depthTexture;

    @Unique private GpuTexture polydium$glintUvs;
    @Unique private GpuTextureView polydium$glintUvsView;

    @Inject(method = "drawToSlot", at = @At("HEAD"))
    private void polydium$captureFoil(int slotX, int slotY, boolean clear, ItemStackRenderState item, CallbackInfo ci) {
        if (!GuiItemBake.foilOverlay(item)) {
            return;
        }
        GpuDevice device = RenderSystem.getDevice();
        if (this.polydium$glintUvs == null) {
            this.polydium$glintUvs = device.createTexture("UI items atlas glint UVs", 13, this.texture.getFormat(), this.textureSize, this.textureSize, 1, 1);
            this.polydium$glintUvsView = device.createTextureView(this.polydium$glintUvs);
            device.createCommandEncoder().clearColorTexture(this.polydium$glintUvs, GuiRenderer.CLEAR_COLOR);
        } else if (clear) {
            int bottom = (slotY + 1) * this.slotTextureSize;
            device.createCommandEncoder().clearColorAndDepthTextures(this.polydium$glintUvs, GuiRenderer.CLEAR_COLOR, this.depthTexture, 0.0,
                slotX * this.slotTextureSize, this.textureSize - bottom, this.slotTextureSize, this.slotTextureSize);
        }
        GuiItemGlint.capture = this.polydium$glintUvsView;
    }

    @Inject(method = "drawToSlot", at = @At("RETURN"))
    private void polydium$endCapture(CallbackInfo ci) {
        GuiItemGlint.capture = null;
    }

    @Inject(method = "getOrUpdate", at = @At("RETURN"))
    private void polydium$exposeGlintUvs(CallbackInfoReturnable<GuiItemAtlas.SlotView> cir) {
        GuiItemGlint.atlasGlintUvs = this.polydium$glintUvsView;
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void polydium$closeGlintUvs(CallbackInfo ci) {
        if (this.polydium$glintUvs != null) {
            if (GuiItemGlint.atlasGlintUvs == this.polydium$glintUvsView) {
                GuiItemGlint.atlasGlintUvs = null;
            }
            this.polydium$glintUvsView.close();
            this.polydium$glintUvs.close();
        }
    }
}
*///?}
