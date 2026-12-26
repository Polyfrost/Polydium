package org.polyfrost.polydium.vulkan.sodium

import com.mojang.blaze3d.systems.RenderSystem
import net.caffeinemc.mods.sodium.client.gl.arena.staging.StagingBuffer
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBuffer
import net.caffeinemc.mods.sodium.client.gl.device.CommandList

import java.nio.ByteBuffer

class VkStagingBuffer : StagingBuffer {
    override fun enqueueCopy(commandList: CommandList, data: ByteBuffer, dst: GlBuffer, writeOffset: Long) {
        RenderSystem.getDevice().createCommandEncoder().writeToBuffer(gpu(dst).slice(writeOffset, data.remaining().toLong()), data)
    }

    override fun flush(commandList: CommandList) {
    }

    override fun delete(commandList: CommandList) {
    }

    override fun flip() {
    }

    override fun getUploadSizeLimit(frameDuration: Long): Long = 25600000L

    override fun toString(): String = "Vulkan"
}
