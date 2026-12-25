package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import net.minecraft.client.renderer.item.ItemStackRenderState
import net.minecraft.client.renderer.item.TrackingItemStackRenderState
import net.minecraft.client.renderer.texture.TextureAtlasSprite
//? if >= 26.1
import net.minecraft.client.gui.render.DynamicAtlasAllocator
import net.minecraft.client.Minecraft
import net.minecraft.client.Options
import net.minecraft.util.Util
import org.polyfrost.polydium.client.PolydiumToggles
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin

object GuiItemBake {
    const val SPRITE = 1

    /**
     * Foil left out of the slot and drawn on top by [GuiItemGlint].
     */
    const val GLINT = 2
    const val FOIL = 4
    private const val GLINT_STEP = 60L
    private val GLINT_MIXINS = !PolydiumMixinPlugin.isDisabled("GuiItemGlint")

    @JvmField var textureTick = 0L
    private var glintFrame = 0L
    private var glintStrength = Double.NaN
    private var glintEpoch = 0L

    private var preparing = false

    interface Access {
        fun `polydium$bake`(reason: Int)

        fun `polydium$baked`(): Int

        fun `polydium$setGlintSprite`(sprite: TextureAtlasSprite)

        fun `polydium$glintSprite`(): TextureAtlasSprite?
    }

    interface Slot {
        fun `polydium$stamp`(): Long

        fun `polydium$setStamp`(stamp: Long)
    }

    @JvmStatic fun begin() {
        preparing = true
        val options = Minecraft.getInstance().options
        val strength = options.glintStrength().get()
        if (strength != glintStrength) {
            glintStrength = strength
            glintEpoch++
        }
        glintFrame = (Util.getMillis() * options.glintSpeed().get() * 8.0).toLong() / GLINT_STEP + glintEpoch
    }

    @JvmStatic fun end() {
        preparing = false
        GuiItemGlint.clear()
    }

    @JvmStatic fun glint(type: ItemStackRenderState.FoilType): Boolean = GLINT_MIXINS && PolydiumToggles.guiItemGlint && type == ItemStackRenderState.FoilType.STANDARD

    @JvmStatic fun animated(state: ItemStackRenderState): Boolean = !preparing || state.isOversizedInGui || state !is TrackingItemStackRenderState

    @JvmStatic fun glintOverlay(state: ItemStackRenderState): Boolean = preparing && (state.uncheckedCast<Access>().`polydium$baked`() and (GLINT or FOIL)) == GLINT && !state.isAnimated

    //? if >= 26.1 {
    @JvmStatic fun refresh(state: DynamicAtlasAllocator.SlotState, slot: DynamicAtlasAllocator.Slot, item: TrackingItemStackRenderState): DynamicAtlasAllocator.SlotState {
        val stamp = stamp(item)
        val stamped = slot.uncheckedCast<Slot>()
        if (stamp == 0L) {
            stamped.`polydium$setStamp`(0L)
            return state
        }
        val ready = state == DynamicAtlasAllocator.SlotState.READY
        if (ready && stamped.`polydium$stamp`() == stamp) {
            return state
        }
        stamped.`polydium$setStamp`(stamp)
        return if (ready) DynamicAtlasAllocator.SlotState.STALE else state
    }
    //?} else {
    /*@JvmStatic fun redraw(item: TrackingItemStackRenderState, slot: Any?): Boolean {
        if (slot !is Slot) {
            return false
        }
        val stamp = stamp(item)
        if (stamp == 0L) {
            slot.`polydium$setStamp`(0L)
            return false
        }
        if (slot.`polydium$stamp`() == stamp) {
            return false
        }
        slot.`polydium$setStamp`(stamp)
        return true
    }

    @JvmStatic fun stampNewSlot(slot: Any, item: TrackingItemStackRenderState): Any {
        if (slot is Slot) {
            slot.`polydium$setStamp`(stamp(item))
        }
        return slot
    }
    *///?}

    // 0 if Polydium doesn't cache this item
    @JvmStatic private fun stamp(item: TrackingItemStackRenderState): Long {
        if (!preparing || item !is Access) {
            return 0L
        }
        val reasons = item.`polydium$baked`()
        if (reasons == 0 || item.isAnimated) {
            return 0L
        }
        val time = if ((reasons and SPRITE) != 0) textureTick else 0L
        val frame = if ((reasons and FOIL) != 0) glintFrame else 0L
        return ((time + frame) shl 3) or reasons.toLong()
    }
}
//?}
