package org.polyfrost.polydium.vulkan.compat

enum class IndexType(@JvmField val bytes: Int) {
    SHORT(2),
    INT(4);

    companion object {
        @JvmStatic fun least(length: Int): IndexType = if ((length and -65536) != 0) INT else SHORT
    }
}
