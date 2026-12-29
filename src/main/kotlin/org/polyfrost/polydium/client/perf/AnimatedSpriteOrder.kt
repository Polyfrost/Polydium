package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.google.common.collect.ImmutableList
import net.minecraft.client.renderer.texture.SpriteContents

interface InterpolatedSprite {
    fun `polydium$interpolateFrames`(): Boolean {
        throw UnsupportedOperationException()
    }

    fun `polydium$interpolateFrames`(interpolate: Boolean) {
        throw UnsupportedOperationException()
    }
}

object AnimatedSpriteOrder {
    @JvmStatic fun group(states: List<SpriteContents.AnimationState>): ImmutableList<SpriteContents.AnimationState> {
        val grouped = ImmutableList.builderWithExpectedSize<SpriteContents.AnimationState>(states.size)

        for (state in states) {
            if (state.`polydium$interpolateFrames`())
                grouped.add(state)
        }

        for (state in states) {
            if (!state.`polydium$interpolateFrames`())
                grouped.add(state)
        }

        return grouped.build()
    }
}
//?}
