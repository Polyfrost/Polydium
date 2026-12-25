package org.polyfrost.polydium.vulkan.compat

//? if < 26.1 {
/*import java.util.Locale

class GLFWErrorCapture {
  @JvmRecord data class Error(val error: Int, val description: String) {
    override fun toString(): String = String.format(Locale.ROOT, "[GLFW 0x%X] %s", this.error, this.description)
  }
}
*///?}
