package org.polyfrost.polydium.client.perf

// Ported from Argentum (ParticleMixin) with permission from rdh
class ParticleSectionVisibility private constructor() {
    interface Access {
        fun `polydium$sectionVisibleTick`(): Long

        fun `polydium$sectionVisibleTick`(tick: Long)
    }
}
