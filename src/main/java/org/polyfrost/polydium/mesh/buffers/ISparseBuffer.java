/*
 * Part of the Nvidium (https://github.com/MCRcortex/nvidium) port in Polydium: backend-neutral view of
 * src/main/java/me/cortex/nvidium/gl/RenderDevice.java, util/UploadingBufferStream.java and gl/buffers/PersistentSparseAddressableBuffer.java.
 * Copyright (C) Cortex and the Nvidium contributors
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.buffers;

public interface ISparseBuffer extends IDeviceMappedBuffer {
    long PAGE_SIZE = 1<<20;

    void ensureAllocated(long addr, long size);

    void deallocate(long addr, long size);

    int getPagesCommitted();
}
