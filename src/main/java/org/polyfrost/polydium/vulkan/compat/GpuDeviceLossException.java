package org.polyfrost.polydium.vulkan.compat;

@SuppressWarnings("serial") // backported from vanilla's decompiled Vulkan backend and kept close to it
public class GpuDeviceLossException extends RuntimeException {
    public GpuDeviceLossException(final String message) {
        super(message);
    }
}
