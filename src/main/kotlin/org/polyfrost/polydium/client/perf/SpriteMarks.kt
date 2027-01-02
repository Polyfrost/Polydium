package org.polyfrost.polydium.client.perf

import it.unimi.dsi.fastutil.objects.ReferenceArrayList

object SpriteMarks {
    private val pending = ReferenceArrayList<Runnable>()

    @JvmStatic var tick = 0L
        private set

    @JvmStatic fun defer(marker: Runnable) {
        if (!pending.contains(marker))
            pending.add(marker)
    }

    @JvmStatic fun cancel(marker: Runnable) {
        pending.remove(marker)
    }

    @JvmStatic fun beforeAtlasTick() {
        tick++

        if (pending.isEmpty)
            return

        try {
            for (marker in pending)
                marker.run()
        } finally {
            pending.clear()
        }
    }
}
