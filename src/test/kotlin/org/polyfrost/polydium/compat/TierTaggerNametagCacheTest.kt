package org.polyfrost.polydium.compat

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.FontGeneration
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.lang.ref.WeakReference
import java.util.UUID

class TierTaggerNametagCacheTest {
    private class Config(@JvmField var color: Any)

    private class Level {
        val entities = ArrayList<Any>()
    }

    private class Player(@JvmField val level: Level)

    private class TextDisplay : TierTaggerNametagCache.Holder {
        private var entry: TierTaggerNametagCache.Entry? = null
        override fun `polydium$tierEntry`() = entry
        override fun `polydium$setTierEntry`(entry: TierTaggerNametagCache.Entry?) {
            this.entry = entry
        }
    }

    private val uuid = UUID(0, 1)
    private val config = Config("red")
    private val tiers = HashMap<UUID, Any>()
    private val handles = TierTaggerNametagCache.Handles(
        MethodHandles.constant(Any::class.java, config),
        tiers,
        arrayOf(
            MethodHandles.lookup().findGetter(Config::class.java, "color", Any::class.java)
                .asType(MethodType.methodType(Any::class.java, Any::class.java))
        )
    )

    private fun lookup(display: TextDisplay, player: Any, info: Any) =
        TierTaggerNametagCache.cached(handles, display, player, uuid, info)

    @Test
    fun `reuses the output until an input changes`() {
        val display = TextDisplay()
        val player = Any()
        val info = Any()
        val output = Any()

        fun recomputes(player: Any, info: Any) {
            assertNull(lookup(display, player, info))
            TierTaggerNametagCache.store(display, output)
            assertSame(output, lookup(display, player, info))
        }

        recomputes(player, info)
        TierTaggerNametagCache.store(display, Any())
        assertSame(output, lookup(display, player, info))
        recomputes(player, Any())
        recomputes(Any(), info)
        recomputes(player, info)
        tiers[uuid] = Any()
        recomputes(player, info)
        val colors = hashMapOf("HT1" to 1)
        config.color = colors
        recomputes(player, info)
        colors["HT1"] = 2
        recomputes(player, info)
        TierTaggerNametagCache.invalidate()
        recomputes(player, info)
        FontGeneration.bump()
        recomputes(player, info)
    }

    @Test
    fun `a cached nametag does not keep its world alive`() {
        val level = cachedNametagInAbandonedLevel()
        repeat(50) {
            if (level.get() == null) return
            System.gc()
            Thread.sleep(20)
        }
        assertNull(level.get())
    }

    private fun cachedNametagInAbandonedLevel(): WeakReference<Level> {
        val level = Level()
        val player = Player(level)
        val display = TextDisplay()
        level.entities += player
        level.entities += display
        val info = Any()
        val output = Any()
        assertNull(lookup(display, player, info))
        TierTaggerNametagCache.store(display, output)
        assertSame(output, lookup(display, player, info))
        return WeakReference(level)
    }
}
