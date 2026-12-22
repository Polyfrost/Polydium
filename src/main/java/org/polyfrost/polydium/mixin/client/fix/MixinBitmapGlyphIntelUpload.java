package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.2 {
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
//? if >= 26.3 {
import com.mojang.renderpearl.api.device.DeviceInfo;
//?} else {
/*import com.mojang.blaze3d.systems.DeviceInfo;
*///?}
import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.gui.font.providers.BitmapProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

// Intel iGPUs on OpenGL can lose glyphs copied from the font's persistently mapped staging buffer.
@Mixin(targets = "net.minecraft.client.gui.font.providers.BitmapProvider$Glyph$1")
public abstract class MixinBitmapGlyphIntelUpload {
    @Shadow
    @Final
    BitmapProvider.Glyph this$0;

    @Inject(method = "upload", at = @At("HEAD"), cancellable = true)
    private void polydium$uploadFromClientMemory(int x, int y, GpuTexture texture, CallbackInfo ci) {
        BitmapProvider.Glyph glyph = this.this$0;
        if (glyph.width() <= 0 || glyph.height() <= 0 || !polydium$isIntelIntegratedGl()) return;

        try (NativeImage pixels = new NativeImage(glyph.width(), glyph.height(), false)) {
            glyph.imageData().image.copyRect(pixels, glyph.offsetX(), glyph.offsetY(), 0, 0, glyph.width(), glyph.height(), false, false);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, pixels.getPixelBytes(), 0, 0, x, y, glyph.width(), glyph.height());
        }
        ci.cancel();
    }

    @Unique
    private static boolean polydium$isIntelIntegratedGl() {
        DeviceInfo info = RenderSystem.getDevice().getDeviceInfo();
        return "OpenGL".equals(info.backendName())
                && info.features().persistentMapping()
                && info.vendorName().toLowerCase(Locale.ROOT).contains("intel")
                && !info.name().toLowerCase(Locale.ROOT).contains("arc")
                && !info.driverInfo().contains("Mesa");
    }
}
//?}
