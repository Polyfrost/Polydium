package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(MipmapGenerator.class)
public abstract class MixinMipmapCoverage {
    @Unique
    private static final float MARGIN = 1.0E-6F;

    @AllowInjector.OriginalCall(reason = "Computes the same coverage faster; running the original too would double the work")
    @WrapMethod(method = "alphaTestCoverage")
    private static float polydium$alphaTestCoverage(NativeImage image, float alphaRef, float alphaScale, Operation<Float> original) {
        int width = image.getWidth();
        int height = image.getHeight();
        float coverage = 0.0F;
        if (width < 2 || height < 2)
            return coverage / ((width - 1) * (height - 1));

        float[] top = new float[width];
        float[] bottom = new float[width];
        polydium$readRow(image, 0, alphaScale, top);
        for (int y = 0; y < height - 1; y++) {
            polydium$readRow(image, y + 1, alphaScale, bottom);
            for (int x = 0; x < width - 1; x++) {
                float alpha00 = top[x];
                float alpha10 = top[x + 1];
                float alpha01 = bottom[x];
                float alpha11 = bottom[x + 1];
                float min = Math.min(Math.min(alpha00, alpha10), Math.min(alpha01, alpha11));
                float max = Math.max(Math.max(alpha00, alpha10), Math.max(alpha01, alpha11));
                int texelCoverage;
                if (min - alphaRef > MARGIN)
                    texelCoverage = 16;
                else
                    if (alphaRef - max > MARGIN)
                        texelCoverage = 0;
                    else
                        texelCoverage = polydium$subsamples(alpha00, alpha10, alpha01, alpha11, alphaRef);
                coverage += texelCoverage / 16.0F;
            }
            float[] swap = top;
            top = bottom;
            bottom = swap;
        }

        return coverage / ((width - 1) * (height - 1));
    }

    @Unique
    private static void polydium$readRow(NativeImage image, int y, float alphaScale, float[] row) {
        for (int x = 0; x < row.length; x++)
            row[x] = Math.clamp(ARGB.alphaFloat(image.getPixel(x, y)) * alphaScale, 0.0F, 1.0F);
    }

    @Unique
    private static int polydium$subsamples(float alpha00, float alpha10, float alpha01, float alpha11, float alphaRef) {
        int count = 0;
        for (int subsampleY = 0; subsampleY < 4; subsampleY++) {
            float fy = (subsampleY + 0.5F) / 4.0F;
            for (int subsampleX = 0; subsampleX < 4; subsampleX++) {
                float fx = (subsampleX + 0.5F) / 4.0F;
                float alpha = alpha00 * (1.0F - fx) * (1.0F - fy) + alpha10 * fx * (1.0F - fy) + alpha01 * (1.0F - fx) * fy + alpha11 * fx * fy;
                if (alpha > alphaRef)
                    count++;
            }
        }
        return count;
    }
}
//?}
