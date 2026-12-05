package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.opengl.GlBuffer;
import org.polyfrost.polydium.mixin.client.perf.DirectStateAccessInvoker;
import org.polyfrost.polydium.mixin.client.perf.GlBufferAccessor;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class PersistentUniformView implements GpuBuffer.MappedView {
    private static final boolean FLUSH_EXPLICIT = PolydiumMixinPlugin.isDisabled("org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlBufferMapFlags");

    private GpuBuffer buffer;
    private long offset;
    private long length;
    private ByteBuffer data;

    public PersistentUniformView over(GpuBuffer buffer, ByteBuffer persistent, GpuBufferSlice slice) {
        this.buffer = buffer;
        this.offset = slice.offset();
        this.length = slice.length();
        this.data = persistent.slice((int) this.offset, (int) this.length).order(ByteOrder.nativeOrder());
        return this;
    }

    @Override
    public ByteBuffer data() {
        return this.data;
    }

    @Override
    public void close() {
        if (!FLUSH_EXPLICIT || !(this.buffer instanceof GlBuffer glBuffer)) {
            return;
        }
        GlBufferAccessor accessor = (GlBufferAccessor) glBuffer;
        ((DirectStateAccessInvoker) accessor.polydium$dsa()).polydium$flushMappedBufferRange(accessor.polydium$handle(), /^? if >= 1.21.11 {^/this.offset, this.length/^?} else {^//^(int) this.offset, (int) this.length^//^?}^/ /^? if >= 1.21.10 {^/, glBuffer.usage()/^?}^/);
    }
}
*///?}
