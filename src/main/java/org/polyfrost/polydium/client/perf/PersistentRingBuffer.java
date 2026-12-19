package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.renderer.MappableRingBuffer;

import java.nio.ByteBuffer;

public interface PersistentRingBuffer {
    @Nullable
    ByteBuffer polydium$persistentData(GpuBuffer buffer);

    void polydium$releasePersistentViews();

    static @Nullable ByteBuffer persistentData(MappableRingBuffer ring, GpuBuffer buffer) {
        return ring instanceof PersistentRingBuffer persistent ? persistent.polydium$persistentData(buffer) : null;
    }

    static void release(MappableRingBuffer ring) {
        if (ring instanceof PersistentRingBuffer persistent) {
            persistent.polydium$releasePersistentViews();
        }
    }
}
//?}
