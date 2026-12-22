package org.polyfrost.polydium.vulkan.compat

//? if < 26.1 {
/*@JvmRecord data class DepthStencilState(val depthTest: CompareOp, val writeDepth: Boolean, val depthBiasScaleFactor: Float, val depthBiasConstant: Float) {
  constructor(depthTest: CompareOp, depthWrite: Boolean) : this(depthTest, depthWrite, 0.0F, 0.0F) {
  }

    companion object {
      @JvmField val DEFAULT = DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, true)
    }
}
*///?}
