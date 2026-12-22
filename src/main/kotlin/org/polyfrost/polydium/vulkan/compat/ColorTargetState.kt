package org.polyfrost.polydium.vulkan.compat

//? if < 26.1 {
/*import com.mojang.renderpearl.api.pipeline.BlendFunction
import java.util.Optional

@JvmRecord data class ColorTargetState(val blendFunction: Optional<BlendFunction>, val writeMask: Int) {
  constructor(blendFunction: BlendFunction) : this(Optional.of(blendFunction), 15) {
  }

  fun writeRed(): Boolean = (this.writeMask and 1) != 0

  fun writeGreen(): Boolean = (this.writeMask and 2) != 0

  fun writeBlue(): Boolean = (this.writeMask and 4) != 0

  fun writeAlpha(): Boolean = (this.writeMask and 8) != 0

    companion object {
      const val WRITE_RED = 1
      const val WRITE_GREEN = 2
      const val WRITE_BLUE = 4
      const val WRITE_ALPHA = 8
      const val WRITE_COLOR = 7
      const val WRITE_ALL = 15
      const val WRITE_NONE = 0
      @JvmField val DEFAULT = ColorTargetState(Optional.empty(), 15)
    }
}
*///?}
