package org.polyfrost.polydium.vulkan.compat

import org.polyfrost.polydium.vulkan.compat.BlendFactor
import org.polyfrost.polydium.vulkan.compat.BlendOp

@JvmRecord data class BlendEquation(val sourceFactor: BlendFactor, val destFactor: BlendFactor, val op: BlendOp)
