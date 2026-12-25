package org.polyfrost.polydium.client.perf

import org.joml.Matrix4f

object SinglePassTextShadow {
    private var pendingPose: Matrix4f? = null

    @JvmStatic fun offer(pose: Matrix4f) {
        pendingPose = pose
    }

    @JvmStatic fun take(): Matrix4f? {
        val pose = pendingPose
        pendingPose = null
        return pose
    }
}
