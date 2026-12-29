package org.polyfrost.polydium.vulkan.compat

@JvmRecord data class DeviceFeatures(val shaderDrawParameters: Boolean, val multiDrawDirectInterleaved: Boolean, val multiDrawDirectSeparate: Boolean, val multiDrawIndirect: Boolean, val drawIndirect: Boolean, val nonZeroFirstInstance: Boolean, val persistentMapping: Boolean)
