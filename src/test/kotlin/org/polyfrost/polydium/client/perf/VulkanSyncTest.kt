package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.lwjgl.vulkan.KHRSynchronization2
import org.lwjgl.vulkan.VK10

class VulkanSyncTest {
    @Test
    fun keepsStagesThatOnlySynchronization2Has() {
        assertEquals(VK10.VK_PIPELINE_STAGE_TRANSFER_BIT, VulkanSync.legacyStages(KHRSynchronization2.VK_PIPELINE_STAGE_2_COPY_BIT_KHR))
        assertEquals(
            VK10.VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT or VK10.VK_PIPELINE_STAGE_TRANSFER_BIT,
            VulkanSync.legacyStages(KHRSynchronization2.VK_PIPELINE_STAGE_2_COMPUTE_SHADER_BIT_KHR or KHRSynchronization2.VK_PIPELINE_STAGE_2_CLEAR_BIT_KHR)
        )
        assertEquals(VK10.VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VulkanSync.legacyStages(KHRSynchronization2.VK_PIPELINE_STAGE_2_INDEX_INPUT_BIT_KHR))
        assertEquals(VK10.VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VulkanSync.legacyStages(KHRSynchronization2.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT_KHR))
    }

    @Test
    fun keepsAccessThatOnlySynchronization2Has() {
        assertEquals(VK10.VK_ACCESS_SHADER_READ_BIT, VulkanSync.legacyAccess(KHRSynchronization2.VK_ACCESS_2_SHADER_SAMPLED_READ_BIT_KHR))
        assertEquals(
            VK10.VK_ACCESS_MEMORY_READ_BIT or VK10.VK_ACCESS_MEMORY_WRITE_BIT,
            VulkanSync.legacyAccess(KHRSynchronization2.VK_ACCESS_2_SHADER_STORAGE_WRITE_BIT_KHR)
        )
    }
}
//?}
