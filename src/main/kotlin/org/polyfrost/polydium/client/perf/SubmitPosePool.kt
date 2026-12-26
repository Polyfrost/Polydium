package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.blaze3d.vertex.PoseStack

object SubmitPosePool {
    private const val CAPACITY = 4096
    private val POSES = arrayOfNulls<PoseStack.Pose>(CAPACITY)
    private var next = 0

    @JvmStatic fun copy(source: PoseStack.Pose, original: Operation<PoseStack.Pose>): PoseStack.Pose {
        if (next == CAPACITY || !RenderSystem.isOnRenderThread()) {
            return original.call(source)
        }
        val pose = POSES[next]
        if (pose == null) {
            val copy = original.call(source)
            POSES[next++] = copy
            return copy
        }
        next++
        pose.set(source)
        return pose
    }

    @JvmStatic fun recycle() {
        next = 0
    }
}
//?}
