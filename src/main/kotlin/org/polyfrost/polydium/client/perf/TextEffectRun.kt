package org.polyfrost.polydium.client.perf

class TextEffectRun {
    @JvmField var index = -1

    @JvmField var extended = false

    @JvmField var x0 = 0f

    @JvmField var x1 = 0f
    private var y0 = 0f
    private var y1 = 0f
    private var depth = 0f
    private var color = 0
    private var shadowColor = 0
    private var shadowOffset = 0f

    fun continues(x0: Float, y0: Float, y1: Float, depth: Float, color: Int, shadowColor: Int, shadowOffset: Float): Boolean {
        return this.index >= 0 && this.x1 == x0 && this.y0 == y0 && this.y1 == y1 && this.depth == depth
            && this.color == color && this.shadowColor == shadowColor && this.shadowOffset == shadowOffset
    }

    fun start(x0: Float, y0: Float, x1: Float, y1: Float, depth: Float, color: Int, shadowColor: Int, shadowOffset: Float) {
        this.index = -1
        this.extended = false
        this.x0 = x0
        this.x1 = x1
        this.y0 = y0
        this.y1 = y1
        this.depth = depth
        this.color = color
        this.shadowColor = shadowColor
        this.shadowOffset = shadowOffset
    }
}
