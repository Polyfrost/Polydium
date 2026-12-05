package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.8 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.opengl.GlStateManager;
//? if >= 1.21.11 {
import net.minecraft.util.Util;
//?} else {
/^import net.minecraft.Util;
^///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.blaze3d.opengl.GlCommandEncoder")
public abstract class MixinGlMapInvalidateDx12 {
    @Unique
    private static Boolean polydium$glOnDx12;

    @ModifyExpressionValue(method = "mapBuffer(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;ZZ)Lcom/mojang/blaze3d/buffers/GpuBuffer$MappedView;", at = @At(value = "CONSTANT", args = "intValue=34"))
    private int polydium$dropInvalidateRange(int flags) {
        if (polydium$glOnDx12 == null) {
            polydium$glOnDx12 = Util.getPlatform() == Util.OS.WINDOWS && Util.isAarch64() || GlStateManager._getString(7937).startsWith("D3D12");
        }
        return polydium$glOnDx12 ? flags & ~32 : flags;
    }
}
*///?}
