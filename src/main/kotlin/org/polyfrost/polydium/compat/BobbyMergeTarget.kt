package org.polyfrost.polydium.compat

interface BobbyMergeTarget {
    fun `polydium$getMergeTarget`(): Int

    fun `polydium$setMergeTarget`(target: Int)

    fun `polydium$areQueuedSavesDone`(): Boolean

    companion object {
        const val NONE = -1
    }
}
