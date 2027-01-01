package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(TextureUtil.class)
public abstract class MixinTextureSolidify {
    @AllowInjector.OriginalCall(reason = "Solidifies the image in one pass; running vanilla's version too would redo it")
    @WrapMethod(method = "solidify")
    private static void polydium$solidify(NativeImage image, Operation<Void> original) {
        int width = image.getWidth();
        int height = image.getHeight();
        int size = width * height;
        boolean[] filled = new boolean[size];
        int opaque = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (ARGB.alpha(image.getPixel(x, y)) != 0) {
                    filled[x + y * width] = true;
                    opaque++;
                }
            }
        }
        if (opaque == size)
            return;

        if (opaque == 0) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++)
                    image.setPixel(x, y, 0);
            }
            return;
        }

        int[] queue = new int[size];
        int tail = 0;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int index = x + y * width;
                if (!filled[index])
                    continue;
                if ((x + 1 < width && !filled[index + 1]) || (x > 0 && !filled[index - 1])
                        || (y + 1 < height && !filled[index + width]) || (y > 0 && !filled[index - width]))
                    queue[tail++] = index;
            }
        }

        for (int head = 0; head < tail; head++) {
            int index = queue[head];
            int x = index % width;
            int y = index / width;
            int color = ARGB.color(0, image.getPixel(x, y));
            if (x + 1 < width && !filled[index + 1]) {
                filled[index + 1] = true;
                image.setPixel(x + 1, y, color);
                queue[tail++] = index + 1;
            }
            if (x > 0 && !filled[index - 1]) {
                filled[index - 1] = true;
                image.setPixel(x - 1, y, color);
                queue[tail++] = index - 1;
            }
            if (y + 1 < height && !filled[index + width]) {
                filled[index + width] = true;
                image.setPixel(x, y + 1, color);
                queue[tail++] = index + width;
            }
            if (y > 0 && !filled[index - width]) {
                filled[index - width] = true;
                image.setPixel(x, y - 1, color);
                queue[tail++] = index - width;
            }
        }
    }
}
//?}
