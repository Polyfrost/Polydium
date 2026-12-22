package org.polyfrost.polydium.vulkan.compat

class SurfaceException : Exception {
    constructor(message: String) : super(message) {
    }

    constructor(cause: Throwable) : super(cause) {
    }
}
