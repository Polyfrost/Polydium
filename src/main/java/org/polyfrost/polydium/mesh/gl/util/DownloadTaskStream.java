/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/util/DownloadTaskStream.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.gl.util;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import org.polyfrost.polydium.mesh.gl.GlFence;
import org.polyfrost.polydium.mesh.gl.RenderDevice;
import org.polyfrost.polydium.mesh.buffers.Buffer;
import org.polyfrost.polydium.mesh.gl.buffers.PersistentClientMappedBuffer;
import org.polyfrost.polydium.mesh.util.SegmentedManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class DownloadTaskStream {
    public interface IDownloadFinishedCallback {void accept(long addr);}

    private record Download(long addr, IDownloadFinishedCallback callback) {}

    private final SegmentedManager allocator = new SegmentedManager();
    private final RenderDevice device;
    private PersistentClientMappedBuffer buffer;

    private int cidx;
    private final ObjectList<Download>[] allocations;
    private final GlFence[] fences;
    public DownloadTaskStream(RenderDevice device, int frames, long size) {
        this.device = device;
        allocator.setLimit(size);
        buffer = new PersistentClientMappedBuffer(size, true);
        TickableManager.register(this);
        allocations = new ObjectList[frames];
        fences = new GlFence[frames];
        for (int i = 0; i < frames; i++) {
            allocations[i] = new ObjectArrayList<>();
        }
    }

    public void download(Buffer source, long offset, int size, IDownloadFinishedCallback callback) {
        long addr = allocator.alloc(size);
        device.copyBuffer(source, buffer, offset, addr, size);
        allocations[cidx].add(new Download(addr, callback));
    }

    void tick() {
        if (!allocations[cidx].isEmpty()) {
            fences[cidx] = new GlFence();
        }
        cidx = (cidx+1)%allocations.length;
        if (fences[cidx] != null) {
            fences[cidx].waitSignaled();
            fences[cidx].free();
            fences[cidx] = null;
        }
        for (var download : allocations[cidx]) {
            download.callback.accept(download.addr + buffer.clientAddress());
            allocator.free(download.addr);
        }
        allocations[cidx].clear();
    }

    public void delete() {
        TickableManager.remove(this);
        for (GlFence fence : fences) {
            if (fence != null) {
                fence.free();
            }
        }
        buffer.delete();
    }
}
