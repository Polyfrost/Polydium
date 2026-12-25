package org.polyfrost.polydium.vulkan.compat

@JvmRecord data class HintsAndWorkarounds(val writeToBufferIsSlow: Boolean, val anisotropyHasKnownIssues: Boolean)
