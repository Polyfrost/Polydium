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
        GuiItemGlint.beginCapture(this.polydium$glintUvsView);
    }

    @Inject(method = "drawToSlot", at = @At("RETURN"))
    private void polydium$endCapture(int slotX, int slotY, boolean clear, ItemStackRenderState item, CallbackInfo ci) {
        GuiItemGlint.endCapture(item);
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
        GuiItemGlint.forgetCaptures();
    }
}
*///?} else if >= 1.21.11 && < 26.1 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import org.polyfrost.polydium.client.perf.GuiItemBake;
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.Map;

@Mixin(GuiRenderer.class)
public class MixinGuiItemGlintCaptureAtlas {
    @Shadow private GpuTexture itemsAtlas;
    @Shadow private GpuTexture itemsAtlasDepth;

    @Unique private final Map<GpuTexture, GpuTextureView> polydium$glintUvs = new IdentityHashMap<>();

    @Inject(method = "renderItemToAtlas", at = @At("HEAD"))
    private void polydium$captureFoil(TrackingItemStackRenderState item, PoseStack poseStack, int x, int y, int size, CallbackInfo ci) {
        if (!GuiItemBake.foilOverlay(item)) {
            return;
        }
        GpuDevice device = RenderSystem.getDevice();
        GpuTextureView glintUvs = this.polydium$glintUvs.get(this.itemsAtlas);
        int atlasSize = this.itemsAtlas.getWidth(0);
        if (glintUvs == null) {
            GpuTexture texture = device.createTexture("UI items atlas glint UVs", 13, this.itemsAtlas.getFormat(), atlasSize, atlasSize, 1, 1);
            glintUvs = device.createTextureView(texture);
            this.polydium$glintUvs.put(this.itemsAtlas, glintUvs);
            device.createCommandEncoder().clearColorTexture(texture, GuiRenderer.CLEAR_COLOR);
        } else {
            device.createCommandEncoder().clearColorAndDepthTextures(glintUvs.texture(), GuiRenderer.CLEAR_COLOR, this.itemsAtlasDepth, 1.0,
                x, atlasSize - y - size, size, size);
        }
        GuiItemGlint.beginCapture(glintUvs);
    }

    @Inject(method = "renderItemToAtlas", at = @At("RETURN"))
    private void polydium$endCapture(TrackingItemStackRenderState item, PoseStack poseStack, int x, int y, int size, CallbackInfo ci) {
        GuiItemGlint.endCapture(item);
    }

    @Inject(method = "submitBlitFromItemAtlas", at = @At("HEAD"))
    private void polydium$exposeGlintUvs(CallbackInfo ci) {
        GuiItemGlint.atlasGlintUvs = this.polydium$glintUvs.get(this.itemsAtlas);
    }

    @Inject(method = "invalidateItemAtlas", at = @At("HEAD"))
    private void polydium$closeAtlasGlintUvs(CallbackInfo ci) {
        polydium$close(this.polydium$glintUvs.remove(this.itemsAtlas));
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$closeGlintUvs(CallbackInfo ci) {
        this.polydium$glintUvs.values().forEach(MixinGuiItemGlintCaptureAtlas::polydium$close);
        this.polydium$glintUvs.clear();
    }

    @Unique
    private static void polydium$close(GpuTextureView glintUvs) {
        GuiItemGlint.forgetCaptures();
        if (glintUvs == null) {
            return;
        }
        if (GuiItemGlint.atlasGlintUvs == glintUvs) {
            GuiItemGlint.atlasGlintUvs = null;
        }
        glintUvs.texture().close();
        glintUvs.close();
    }
}
*///?}
