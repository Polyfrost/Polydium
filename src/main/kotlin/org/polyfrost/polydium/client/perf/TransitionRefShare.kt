package org.polyfrost.polydium.client.perf

//? if >= 1.21.2 {
import java.lang.ref.WeakReference

object TransitionRefShare {
    interface Holder {
        fun `polydium$transitionRef`(): WeakReference<Any>?

        fun `polydium$setTransitionRef`(ref: WeakReference<Any>)
    }

    @JvmStatic fun of(entity: Any): WeakReference<Any> {
        if (entity !is Holder)
            return WeakReference(entity)
        var ref = entity.`polydium$transitionRef`()
        if (ref == null || ref.get() !== entity) {
            ref = WeakReference(entity)
            entity.`polydium$setTransitionRef`(ref)
        }
        return ref
    }
}
//?}
