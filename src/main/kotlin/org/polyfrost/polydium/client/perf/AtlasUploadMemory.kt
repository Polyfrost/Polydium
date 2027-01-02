package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanActive
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder
import org.polyfrost.polydium.vulkan.VulkanDevice
*///?}
import net.minecraft.client.renderer.texture.SpriteContents
import net.minecraft.client.renderer.texture.TextureAtlasSprite

object AtlasUploadMemory {
    @JvmField val BATCH_BYTES: Long = java.lang.Long.getLong("polydium.atlasBatchMiB", 32L) shl 20
    private const val MIN_IMAGE_BYTES = 64L shl 10
    private var pendingBytes = 0L

    private fun atlasBytes(width: Int, height: Int, mipLevels: Int): Long = VmaPolicy.imageBytes(4, width, height, 1, mipLevels)

    @JvmStatic fun batches(sprites: List<TextureAtlasSprite>, mipLevels: Int): List<List<TextureAtlasSprite>> {
        val batches = ArrayList<List<TextureAtlasSprite>>()
        var batch = ArrayList<TextureAtlasSprite>()
        var batchBytes = 0L
        for (sprite in sprites) {
            val contents = sprite.contents()
            if (contents.isAnimated) {
                continue
            }
            val bytes = spriteBytes(contents, mipLevels)
            if (batch.isNotEmpty() && batchBytes + bytes > BATCH_BYTES) {
                batches.add(batch)
                batch = ArrayList()
                batchBytes = 0
            }
            batch.add(sprite)
            batchBytes += bytes
        }
        if (batch.isNotEmpty()) {
            batches.add(batch)
        }
        return batches
    }

    private fun spriteBytes(contents: SpriteContents, mipLevels: Int): Long =
        stagingBytes(contents, mipLevels) + maxOf(atlasBytes(contents.width(), contents.height(), mipLevels), MIN_IMAGE_BYTES)

    private fun stagingBytes(contents: SpriteContents, mipLevels: Int): Long =
        contents.byMipLevel[0].let { atlasBytes(it.width, it.height, mipLevels) }

    @JvmStatic fun beforeAnimation(sprite: TextureAtlasSprite, mipLevels: Int) {
        reserve(stagingBytes(sprite.contents(), mipLevels))
    }

    @JvmStatic fun beforeUpload(batch: List<TextureAtlasSprite>, mipLevels: Int) {
        reserve(batch.sumOf { spriteBytes(it.contents(), mipLevels) })
    }

    private fun reserve(bytes: Long) {
        if (pendingBytes > 0 && pendingBytes + bytes > BATCH_BYTES) {
            retire()
        }
        pendingBytes += bytes
    }

    @JvmStatic fun enabled(): Boolean {
        if (!VmaPolicy.memoryConstrained()) {
            return false
        }
        //? if >= 26.2 {
        return "Vulkan".equals(RenderSystem.getDevice().deviceInfo.backendName(), ignoreCase = true)
        //?} else
        /*return VulkanActive.active*/
    }

    @JvmStatic fun retire() {
        repeat(VulkanCommandEncoder.MAX_SUBMITS_IN_FLIGHT + 1) {
            //? if >= 26.2 {
            RenderSystem.getDevice().createCommandEncoder().submit()
            //?} else
            /*checkNotNull(VulkanDevice.active).createCommandEncoder().submit()*/
        }
        BackgroundDestroyer.drain()
        pendingBytes = 0
    }
}
//?}
