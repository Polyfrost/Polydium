package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Arrays;

@Mixin(TextureUtil.class)
public abstract class MixinTextureSolidify {
    @WrapMethod(method = "solidify")
    private static void polydium$solidify(NativeImage image, Operation<Void> original) {
        int width = image.getWidth();
        int height = image.getHeight();
        int size = width * height;
        boolean[] opaque = new boolean[size];
        int[] colors = new int[size];
        boolean anyTransparent = false;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = image.getPixel(x, y);
                int index = x + y * width;
                colors[index] = color;
                opaque[index] = ARGB.alpha(color) != 0;
                anyTransparent |= !opaque[index];
            }
        }
        if (!anyTransparent)
            return;

        int[] nearestColor = new int[size];
        int[] distances = new int[size];
        Arrays.fill(distances, Integer.MAX_VALUE);
        int[] queue = new int[size];
        int tail = 0;
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                int index = x + y * width;
                if (!opaque[index])
                    continue;
                distances[index] = 0;
                nearestColor[index] = colors[index];
                if ((x + 1 < width && !opaque[index + 1]) || (x > 0 && !opaque[index - 1])
                        || (y + 1 < height && !opaque[index + width]) || (y > 0 && !opaque[index - width]))
                    queue[tail++] = index;
            }
        }

        for (int head = 0; head < tail; head++) {
            int index = queue[head];
            int x = index % width;
            int y = index / width;
            int next = distances[index] + 1;
            if (x + 1 < width && distances[index + 1] > next) {
                distances[index + 1] = next;
                nearestColor[index + 1] = nearestColor[index];
                queue[tail++] = index + 1;
            }
            if (x > 0 && distances[index - 1] > next) {
                distances[index - 1] = next;
                nearestColor[index - 1] = nearestColor[index];
                queue[tail++] = index - 1;
            }
            if (y + 1 < height && distances[index + width] > next) {
                distances[index + width] = next;
                nearestColor[index + width] = nearestColor[index];
                queue[tail++] = index + width;
            }
            if (y > 0 && distances[index - width] > next) {
                distances[index - width] = next;
                nearestColor[index - width] = nearestColor[index];
                queue[tail++] = index - width;
            }
        }

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = x + y * width;
                if (!opaque[index])
                    image.setPixel(x, y, ARGB.color(0, nearestColor[index]));
            }
        }
    }
}
//?}
