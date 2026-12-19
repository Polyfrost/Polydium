package org.polyfrost.polydium.vulkan.compat;

@SuppressWarnings("serial") // backported from vanilla's decompiled Vulkan backend and kept close to it
public class SurfaceException extends Exception {
    public SurfaceException(final String message) {
        super(message);
    }

    public SurfaceException(final Throwable cause) {
        super(cause);
    }
}
