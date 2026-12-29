package org.polyfrost.polydium.gl;

/**
 * A shader the driver would have rejected. The message goes into the info log.
 */
final class GlslException extends Exception {
    private static final long serialVersionUID = 1L;

    GlslException(String message) {
        super(message);
    }
}
