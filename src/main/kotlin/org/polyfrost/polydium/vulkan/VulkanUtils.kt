package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.minecraftOrNull
import org.polyfrost.polydium.vulkan.compat.GpuDeviceLossException
import com.mojang.renderpearl.api.device.BackendCreationException
import org.polyfrost.polydium.vulkan.checkpoints.CheckpointExtension
import org.polyfrost.polydium.client.perf.PresentThread
import net.minecraft.client.Minecraft
import org.joml.Vector4fc
import org.lwjgl.vulkan.VkClearColorValue

object VulkanUtils {
    @JvmField val KNOWN_PROBLEMATIC_DEVICES: Set<DeviceUUID> = setOf(DeviceUUID(14, 32902, 338), DeviceUUID(14, 32902, 341), DeviceUUID(14, 32902, 343), DeviceUUID(14, 32902, 346), DeviceUUID(14, 32902, 354), DeviceUUID(14, 32902, 358), DeviceUUID(14, 32902, 362), DeviceUUID(14, 32902, 1026), DeviceUUID(14, 32902, 1030), DeviceUUID(14, 32902, 1034), DeviceUUID(14, 32902, 1035), DeviceUUID(14, 32902, 1038), DeviceUUID(14, 32902, 1042), DeviceUUID(14, 32902, 1046), DeviceUUID(14, 32902, 1050), DeviceUUID(14, 32902, 1051), DeviceUUID(14, 32902, 1054), DeviceUUID(14, 32902, 1058), DeviceUUID(14, 32902, 1062), DeviceUUID(14, 32902, 1066), DeviceUUID(14, 32902, 1067), DeviceUUID(14, 32902, 1070), DeviceUUID(14, 32902, 2562), DeviceUUID(14, 32902, 2566), DeviceUUID(14, 32902, 2570), DeviceUUID(14, 32902, 2571), DeviceUUID(14, 32902, 2574), DeviceUUID(14, 32902, 2578), DeviceUUID(14, 32902, 2582), DeviceUUID(14, 32902, 2586), DeviceUUID(14, 32902, 2587), DeviceUUID(14, 32902, 2590), DeviceUUID(14, 32902, 2594), DeviceUUID(14, 32902, 2598), DeviceUUID(14, 32902, 2602), DeviceUUID(14, 32902, 2603), DeviceUUID(14, 32902, 2606), DeviceUUID(14, 32902, 3362), DeviceUUID(14, 32902, 3366), DeviceUUID(14, 32902, 3370), DeviceUUID(14, 32902, 3371), DeviceUUID(14, 32902, 3374), DeviceUUID(14, 32902, 3888), DeviceUUID(14, 32902, 3889), DeviceUUID(14, 32902, 3890), DeviceUUID(14, 32902, 3891), DeviceUUID(14, 32902, 5638), DeviceUUID(14, 32902, 5650), DeviceUUID(14, 32902, 5654), DeviceUUID(14, 32902, 5662), DeviceUUID(14, 32902, 5666), DeviceUUID(14, 32902, 5670), DeviceUUID(14, 32902, 5674), DeviceUUID(14, 32902, 5675), DeviceUUID(14, 32902, 8880), DeviceUUID(14, 32902, 8881), DeviceUUID(14, 32902, 8882), DeviceUUID(14, 32902, 8883))

    @JvmStatic fun roundToward(input: Long, multiple: Long): Long = -Math.floorDiv(-input, multiple) * multiple

    @JvmStatic fun throwIfFailure(result: Int, message: String) {
        if (result < 0) {
            throw BackendCreationException("${resultToString(result)}: $message")
        }
    }

    @JvmStatic fun markLostIfDeviceLost(device: VulkanDevice, result: Int) {
        if (result == -4) {
            device.markLost()
        }
    }

    @JvmStatic fun crashIfFailure(device: VulkanDevice, result: Int, message: String) {
        if (result < 0) {
            val error = "${resultToString(result)}: $message"
            if (result == -4) {
                device.markLost()
                val minecraft = minecraftOrNull()
                if (minecraft != null && !PresentThread.isWorker()) minecraft.stop()
                var loss: GpuDeviceLossException
                try {
                    val checkpoints = device.checkpointExtension().retrieveCheckpoints(true)
                    loss = GpuDeviceLossException("$error\n${formatCheckpoints(checkpoints)}")
                } catch (exception: RuntimeException) {
                    loss = GpuDeviceLossException(error)
                    loss.addSuppressed(exception)
                }
                throw loss
            } else {
                throw IllegalStateException(error)
            }
        }
    }

    @JvmStatic fun formatCheckpoints(queueCheckpoints: List<CheckpointExtension.QueueCheckpoints>): String {
        val result = StringBuilder()

        for (queue in queueCheckpoints) {
            result.append("Queue 0x").append(java.lang.Long.toHexString(queue.queue)).append('\n')

            for (checkpoint in queue.checkpoints) {
                result.append(' ')
                    .append(pipelineStageToString(checkpoint.stage))
                    .append(" = ")
                    .append(checkpoint.type)
                    .append(' ')
                    .append(checkpoint.label)
                    .append('\n')
            }
        }

        return result.toString()
    }

    @JvmStatic fun pipelineStageToString(pipelineStage: Long): String {
        if (pipelineStage == 0L) {
            return "NONE"
        } else if (pipelineStage == 1L) {
            return "TOP_OF_PIPE"
        } else if (pipelineStage == 2L) {
            return "DRAW_INDIRECT"
        } else if (pipelineStage == 4L) {
            return "VERTEX_INPUT"
        } else if (pipelineStage == 8L) {
            return "VERTEX_SHADER"
        } else if (pipelineStage == 16L) {
            return "TESSELLATION_CONTROL_SHADER"
        } else if (pipelineStage == 32L) {
            return "TESSELLATION_EVALUATION_SHADER"
        } else if (pipelineStage == 64L) {
            return "GEOMETRY_SHADER"
        } else if (pipelineStage == 128L) {
            return "FRAGMENT_SHADER"
        } else if (pipelineStage == 256L) {
            return "EARLY_FRAGMENT_TESTS"
        } else if (pipelineStage == 512L) {
            return "LATE_FRAGMENT_TESTS"
        } else if (pipelineStage == 1024L) {
            return "COLOR_ATTACHMENT_OUTPUT"
        } else if (pipelineStage == 2048L) {
            return "COMPUTE_SHADER"
        } else if (pipelineStage == 4096L) {
            return "TRANSFER"
        } else if (pipelineStage == 8192L) {
            return "BOTTOM_OF_PIPE"
        } else if (pipelineStage == 16384L) {
            return "HOST"
        } else if (pipelineStage == 32768L) {
            return "ALL_GRAPHICS"
        } else if (pipelineStage == 65536L) {
            return "ALL_COMMANDS"
        } else if (pipelineStage == 131072L) {
            return "COMMAND_PREPROCESS"
        } else if (pipelineStage == 262144L) {
            return "CONDITIONAL_RENDERING"
        } else if (pipelineStage == 524288L) {
            return "TASK_SHADER"
        } else if (pipelineStage == 1048576L) {
            return "MESH_SHADER"
        } else if (pipelineStage == 2097152L) {
            return "RAY_TRACING_SHADER"
        } else if (pipelineStage == 4194304L) {
            return "FRAGMENT_SHADING_RATE_ATTACHMENT"
        } else if (pipelineStage == 8388608L) {
            return "FRAGMENT_DENSITY_PROCESS"
        } else if (pipelineStage == 16777216L) {
            return "TRANSFORM_FEEDBACK"
        } else if (pipelineStage == 33554432L) {
            return "ACCELERATION_STRUCTURE_BUILD"
        } else if (pipelineStage == 4294967296L) {
            return "COPY"
        } else if (pipelineStage == 8589934592L) {
            return "RESOLVE"
        } else if (pipelineStage == 17179869184L) {
            return "BLIT"
        } else if (pipelineStage == 34359738368L) {
            return "CLEAR"
        } else if (pipelineStage == 68719476736L) {
            return "INDEX_INPUT"
        } else if (pipelineStage == 137438953472L) {
            return "VERTEX_ATTRIBUTE_INPUT"
        } else {
            return if (pipelineStage == 274877906944L) "PRE_RASTERIZATION_SHADERS" else "0x${java.lang.Long.toHexString(pipelineStage)}"
        }
    }

    @JvmStatic fun resultToString(error: Int): String {
        return when (error) {
            -1000257000 -> "VK_ERROR_INVALID_OPAQUE_CAPTURE_ADDRESS"
            -1000161000 -> "VK_ERROR_FRAGMENTATION"
            -1000072003 -> "VK_ERROR_INVALID_EXTERNAL_HANDLE"
            -1000069000 -> "VK_ERROR_OUT_OF_POOL_MEMORY"
            -1000001004 -> "VK_ERROR_OUT_OF_DATE_KHR"
            -1000000001 -> "VK_ERROR_NATIVE_WINDOW_IN_USE_KHR"
            -1000000000 -> "VK_ERROR_SURFACE_LOST_KHR"
            -13 -> "VK_ERROR_UNKNOWN"
            -12 -> "VK_ERROR_FRAGMENTED_POOL"
            -11 -> "VK_ERROR_FORMAT_NOT_SUPPORTED"
            -10 -> "VK_ERROR_TOO_MANY_OBJECTS"
            -9 -> "VK_ERROR_INCOMPATIBLE_DRIVER"
            -8 -> "VK_ERROR_FEATURE_NOT_PRESENT"
            -7 -> "VK_ERROR_EXTENSION_NOT_PRESENT"
            -6 -> "VK_ERROR_LAYER_NOT_PRESENT"
            -5 -> "VK_ERROR_MEMORY_MAP_FAILED"
            -4 -> "VK_ERROR_DEVICE_LOST"
            -3 -> "VK_ERROR_INITIALIZATION_FAILED"
            -2 -> "VK_ERROR_OUT_OF_DEVICE_MEMORY"
            -1 -> "VK_ERROR_OUT_OF_HOST_MEMORY"
            0 -> "VK_SUCCESS"
            1 -> "VK_NOT_READY"
            2 -> "VK_TIMEOUT"
            3 -> "VK_EVENT_SET"
            4 -> "VK_EVENT_RESET"
            5 -> "VK_INCOMPLETE"
            1000001003 -> "VK_SUBOPTIMAL_KHR"
            else -> "0x${Integer.toHexString(error)}"
        }
    }

    @JvmStatic fun hasAllBits(bitfield: Int, bitmask: Int): Boolean = (bitfield and bitmask) == bitmask

    @JvmStatic fun hasAllBits(bitfield: Long, bitmask: Long): Boolean = (bitfield and bitmask) == bitmask

    @JvmStatic fun hasAnyBit(bitfield: Int, bitmask: Int): Boolean = (bitfield and bitmask) != 0

    @JvmStatic fun hasAnyBit(bitfield: Long, bitmask: Long): Boolean = (bitfield and bitmask) != 0L

    @JvmStatic fun hasNoBit(bitfield: Int, bitmask: Int): Boolean = (bitfield and bitmask) == 0

    @JvmStatic fun hasNoBit(bitfield: Long, bitmask: Long): Boolean = (bitfield and bitmask) == 0L

    @JvmStatic fun putArgb(vkClearColor: VkClearColorValue, argb: Vector4fc): VkClearColorValue {
        vkClearColor.float32(0, argb.x())
        vkClearColor.float32(1, argb.y())
        vkClearColor.float32(2, argb.z())
        vkClearColor.float32(3, argb.w())
        return vkClearColor
    }

    @JvmRecord data class DeviceUUID(val driverID: Int, val vendorID: Int, val deviceID: Int)
}
