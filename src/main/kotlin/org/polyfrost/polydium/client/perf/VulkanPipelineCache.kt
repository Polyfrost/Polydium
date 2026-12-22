package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.mojang.logging.LogUtils
import net.fabricmc.loader.api.FabricLoader
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkAllocationCallbacks
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo
import org.lwjgl.vulkan.VkPipelineCacheCreateInfo

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.LongBuffer
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.Arrays
import java.util.concurrent.locks.Lock
import java.util.concurrent.locks.ReadWriteLock
import java.util.concurrent.locks.ReentrantReadWriteLock
import java.util.function.Supplier
import java.util.zip.CRC32

class VulkanPipelineCache {
    private val lock: ReadWriteLock = ReentrantReadWriteLock()
    private var handle = 0L
    private var deviceClosed = false

    fun interface Holder {
        fun `polydium$pipelineCache`(): VulkanPipelineCache
    }

    fun create(device: VkDevice) {
        val saved = load(file())
        val initial = if (saved == null) null else MemoryUtil.memAlloc(saved.size).put(0, saved)
        try {
            this.handle = newCache(device, initial)
            if (this.handle == 0L && initial != null) {
                this.handle = newCache(device, null)
            }
        } finally {
            MemoryUtil.memFree(initial)
        }
    }

    fun <T> compile(compile: Supplier<T>): T {
        val use = this.lock.readLock()
        use.lock()
        try {
            if (this.deviceClosed) {
                throw IllegalStateException("Vulkan device is closed")
            }
            return compile.get()
        } finally {
            use.unlock()
        }
    }

    fun closeDevice() {
        val exclusive = this.lock.writeLock()
        exclusive.lock()
        try {
            this.deviceClosed = true
        } finally {
            exclusive.unlock()
        }
    }

    fun createPipelines(device: VkDevice, createInfos: VkGraphicsPipelineCreateInfo.Buffer, allocator: VkAllocationCallbacks?, pipelines: LongBuffer, original: Operation<Int>): Int {
        val use = this.lock.readLock()
        use.lock()
        try {
            return original.call(device, this.handle, createInfos, allocator, pipelines)
        } finally {
            use.unlock()
        }
    }

    fun destroy(device: VkDevice) {
        val exclusive = this.lock.writeLock()
        exclusive.lock()
        try {
            if (this.handle == 0L) {
                return
            }
            this.save(device)
            VK10.vkDestroyPipelineCache(device, this.handle, null)
            this.handle = 0L
        } finally {
            exclusive.unlock()
        }
    }

    private fun save(device: VkDevice) {
        val stack = MemoryStack.stackPush()
        try {
            val size = stack.callocPointer(1)
            if (VK10.vkGetPipelineCacheData(device, this.handle, size, null) != VK10.VK_SUCCESS) {
                return
            }
            val data = MemoryUtil.memAlloc(size.get(0).toInt())
            try {
                if (VK10.vkGetPipelineCacheData(device, this.handle, size, data) == VK10.VK_SUCCESS) {
                    val bytes = ByteArray(size.get(0).toInt())
                    data.get(0, bytes)
                    save(file(), bytes)
                }
            } finally {
                MemoryUtil.memFree(data)
            }
        } finally {
            stack.close()
        }
    }

    private fun file(): Path = FabricLoader.getInstance().gameDir.resolve("polydium").resolve("pipelines.bin")

    private fun newCache(device: VkDevice, initial: ByteBuffer?): Long {
        val stack = MemoryStack.stackPush()
        try {
            val handle = stack.callocLong(1)
            val info = VkPipelineCacheCreateInfo.calloc(stack).`sType$Default`().pInitialData(initial)
            return if (VK10.vkCreatePipelineCache(device, info, null, handle) == VK10.VK_SUCCESS) handle.get(0) else 0L
        } finally {
            stack.close()
        }
    }

    private fun valid(blob: ByteArray): Boolean {
        if (blob.size <= HEADER_SIZE) {
            return false
        }
        val header = ByteBuffer.wrap(blob).order(ByteOrder.nativeOrder())
        return header.getInt(0) == HEADER_SIZE && header.getInt(4) == 1
    }

    private fun load(file: Path): ByteArray? {
        try {
            val bytes = Files.readAllBytes(file)
            if (bytes.size <= CRC_SIZE || ByteBuffer.wrap(bytes).getInt(0) != crc(bytes)) {
                return null
            }
            val blob = Arrays.copyOfRange(bytes, CRC_SIZE, bytes.size)
            return if (valid(blob)) blob else null
        } catch (e: IOException) {
            return null
        } catch (e: RuntimeException) {
            return null
        }
    }

    private fun save(file: Path, blob: ByteArray) {
        if (!valid(blob)) {
            return
        }
        try {
            val bytes = ByteArray(CRC_SIZE + blob.size)
            System.arraycopy(blob, 0, bytes, CRC_SIZE, blob.size)
            ByteBuffer.wrap(bytes).putInt(0, crc(bytes))
            val directory = file.toAbsolutePath().parent
            Files.createDirectories(directory)
            val temporary = Files.createTempFile(directory, "pipelines", ".tmp")
            try {
                Files.write(temporary, bytes)
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(temporary)
            }
        } catch (e: IOException) {
            LogUtils.getLogger().warn("Could not write pipeline cache file {}", file, e)
        } catch (e: RuntimeException) {
            LogUtils.getLogger().warn("Could not write pipeline cache file {}", file, e)
        }
    }

    private fun crc(bytes: ByteArray): Int {
        val crc = CRC32()
        crc.update(bytes, CRC_SIZE, bytes.size - CRC_SIZE)
        return crc.value.toInt()
    }

    companion object {
        private const val HEADER_SIZE = 32
        private const val CRC_SIZE = 4
    }
}
//?}
