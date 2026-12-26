package org.polyfrost.polydium.compat

//? if >= 1.21.11 && < 26.2 {
/*import net.minecraft.client.renderer.rendertype.RenderType

object NametagBackground {
    private var active = false
    private var background: RenderType? = null

    @JvmStatic fun begin(active: Boolean) {
        this.active = active
        background = null
    }

    // The background is a nametag's first quad. Letters of the same type stay in its batch, so most scenes need no extra draw
    @JvmStatic fun nametagType(type: RenderType): RenderType {
        if (!active) return type
        if (background == null) background = type
        return if (type === background) type.`polydium$forBackground`() else type
    }
}
*///?}
