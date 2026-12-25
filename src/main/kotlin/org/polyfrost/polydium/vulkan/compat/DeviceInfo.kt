package org.polyfrost.polydium.vulkan.compat

@JvmRecord data class DeviceInfo(val name: String, val vendorName: String, val driverInfo: String, val isZZeroToOne: Boolean, val backendName: String, val timestampPeriod: Float, val limits: DeviceLimits, val features: DeviceFeatures, val underlyingExtensions: Set<String>, val hintsAndWorkarounds: HintsAndWorkarounds, val type: DeviceType)
