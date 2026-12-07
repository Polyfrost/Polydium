package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanActive;
import org.polyfrost.polydium.vulkan.VulkanDevice;
*///?}
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

public final class AtlasUploadMemory {
    public static final long BATCH_BYTES = Long.getLong("polydium.atlasBatchMiB", 32L) << 20;
    public static final long RELEASE_BYTES = Long.getLong("polydium.atlasReleaseMiB", 64L) << 20;
    private static final int RETIRE_SUBMITS = 3;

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
            long bytes = atlasBytes(contents.width(), contents.height(), mipLevels);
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

    public static void submit() {
        //? if >= 26.2 {
        RenderSystem.getDevice().createCommandEncoder().submit();
        //?} else {
        /*if (VulkanActive.active) {
            VulkanDevice.active.createCommandEncoder().submit();
        }
        *///?}
    }

    public static void retire() {
        for (int i = 0; i < RETIRE_SUBMITS; i++) {
            submit();
        }
        BackgroundDestroyer.drain();
    }
}
//?}
