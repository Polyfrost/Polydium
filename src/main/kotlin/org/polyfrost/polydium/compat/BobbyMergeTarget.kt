package org.polyfrost.polydium.compat

interface BobbyMergeTarget {
    fun `polydium$getMergeTarget`(): Int

    fun `polydium$setMergeTarget`(target: Int)

    companion object {
        const val NONE = -1
    }
}
