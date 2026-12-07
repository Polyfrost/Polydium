package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanActive;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanDevice;
*///?}
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public final class AtlasUploadMemory {
    public static final long BATCH_BYTES = Long.getLong("polydium.atlasBatchMiB", 32L) << 20;
    public static final long RELEASE_BYTES = Long.getLong("polydium.atlasReleaseMiB", 64L) << 20;
    private static final long MIN_IMAGE_BYTES = 64L << 10;
    private static long pendingBytes;

    private AtlasUploadMemory() {
    }

    public static long atlasBytes(final int width, final int height, final int mipLevels) {
        return VmaPolicy.imageBytes(4, width, height, 1, mipLevels);
    }

    public static List<List<TextureAtlasSprite>> batches(final List<TextureAtlasSprite> sprites, final int mipLevels) {
        List<List<TextureAtlasSprite>> batches = new ArrayList<>();
        List<TextureAtlasSprite> batch = new ArrayList<>();
        long batchBytes = 0;
        for (TextureAtlasSprite sprite : sprites) {
            SpriteContents contents = sprite.contents();
            if (contents.isAnimated()) {
                continue;
            }
            long bytes = spriteBytes(contents, mipLevels);
            if (!batch.isEmpty() && batchBytes + bytes > BATCH_BYTES) {
                batches.add(batch);
                batch = new ArrayList<>();
                batchBytes = 0;
            }
            batch.add(sprite);
            batchBytes += bytes;
        }
        if (!batch.isEmpty()) {
            batches.add(batch);
        }
        return batches;
    }

    private static long spriteBytes(final SpriteContents contents, final int mipLevels) {
        return Math.max(atlasBytes(contents.width(), contents.height(), mipLevels), MIN_IMAGE_BYTES);
    }

    public static void beforeUpload(final List<TextureAtlasSprite> batch, final int mipLevels) {
        long bytes = 0;
        for (TextureAtlasSprite sprite : batch) {
            bytes += spriteBytes(sprite.contents(), mipLevels);
        }
        if (pendingBytes > 0 && pendingBytes + bytes > BATCH_BYTES) {
            retire();
        }
        pendingBytes += bytes;
    }

    public static boolean enabled() {
        if (!VmaPolicy.memoryConstrained()) {
            return false;
        }
        //? if >= 26.2 {
        return "Vulkan".equalsIgnoreCase(RenderSystem.getDevice().getDeviceInfo().backendName());
        //?} else
        /*return VulkanActive.active;*/
    }

    public static void retirePending() {
        if (pendingBytes > 0) {
            retire();
        }
    }

    public static void retire() {
        //? if >= 26.2 {
        int submits = 3;
        //?} else
        /*int submits = VulkanCommandEncoder.MAX_SUBMITS_IN_FLIGHT + 1;*/
        for (int i = 0; i < submits; i++) {
            //? if >= 26.2 {
            RenderSystem.getDevice().createCommandEncoder().submit();
            //?} else
            /*VulkanDevice.active.createCommandEncoder().submit();*/
        }
        BackgroundDestroyer.drain();
        pendingBytes = 0;
    }
}
//?}
