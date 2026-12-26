package org.polyfrost.polydium.client.perf

//? if >= 26.3 {
import com.mojang.blaze3d.pipeline.RenderTarget
import com.mojang.renderpearl.api.commands.RenderPass
import java.util.function.Consumer

object MainPassSwap {
    private var reopened: RenderPass? = null
    private var open: ReopenedMainPass? = null
    private var replaced: RenderPass? = null
    private var taken: RenderPass? = null

    @JvmStatic fun reopen(closed: RenderPass, target: RenderTarget, setup: Consumer<RenderPass>?): RenderPass {
        val pass = ReopenedMainPass(target, setup)

        reopened(closed, pass)
        open = pass

        return pass
    }

    @JvmStatic internal fun reopened(closed: RenderPass, pass: RenderPass) {
        val previous = reopened
        if (previous != null)
            previous.close()
        else
            replaced = closed

        reopened = pass
    }

    @JvmStatic fun peek(): RenderPass? = reopened

    @JvmStatic fun take(): RenderPass? {
        val pass = reopened

        reopened = null

        if (pass != null)
            taken = pass

        return pass
    }

    @JvmStatic fun reclaim(pass: RenderPass): RenderPass {
        val current = if (pass === replaced) taken else null

        replaced = null
        taken = null

        return current ?: pass
    }

    @JvmStatic fun owns(pass: RenderPass): Boolean = pass is ReopenedMainPass

    @JvmStatic fun suspend() {
        open?.suspend()
    }

    @JvmStatic internal fun closed(pass: ReopenedMainPass) {
        if (open === pass)
            open = null
    }
}
//?}
