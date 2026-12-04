package org.polyfrost.polydium.mesh.vk;

//? if >= 1.21.11 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer;
*///?}
import org.polyfrost.polydium.mesh.buffers.IDeviceMappedBuffer;
import org.polyfrost.polydium.mesh.buffers.ISparseBuffer;
import org.polyfrost.polydium.mesh.buffers.MeshDevice;

public final class VkMeshDevice implements MeshDevice {
    public static final int USAGE_STORAGE = 1 << 24;
    //? if >= 26.2 {
    public static final int USAGE_INDIRECT = GpuBuffer.USAGE_INDIRECT_PARAMETERS;
    //?} else
    /*public static final int USAGE_INDIRECT = 512;*/

    @Override
    public VkBuffer createDeviceOnlyMappedBuffer(long size) {
        return create("Polydium mesh terrain", USAGE_STORAGE | GpuBuffer.USAGE_COPY_DST, size);
    }

    @Override
    public ISparseBuffer createSparseBuffer(long totalSize) {
        throw new UnsupportedOperationException("Vulkan mesh terrain uses one fixed-size terrain buffer");
    }

    static long vk(IDeviceMappedBuffer buffer) {
        return ((VkBuffer) buffer).vk();
    }

    static VkBuffer create(String label, int usage, long size) {
        //? if >= 26.2 {
        return new VkBuffer(RenderSystem.getDevice().createBuffer(() -> label, usage, size));
        //?} else
        /*return new VkBuffer(VulkanDevice.active.createBuffer(() -> label, usage, size));*/
    }

    public static final class VkBuffer implements IDeviceMappedBuffer {
        private final GpuBuffer buffer;

        private VkBuffer(GpuBuffer buffer) {
            this.buffer = buffer;
        }

        public long vk() {
            return ((VulkanGpuBuffer) this.buffer).vkBuffer();
        }

        @Override
        public long getSize() {
            return this.buffer.size();
        }

        @Override
        public void delete() {
            this.buffer.close();
        }

        @Override
        public int getId() {
            throw new UnsupportedOperationException("Vulkan buffer has no GL name");
        }

        @Override
        public long getDeviceAddress() {
            throw new UnsupportedOperationException("Vulkan buffer has no GL device address");
        }
    }
}
//?}
