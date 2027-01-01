package org.polyfrost.polydium.client.perf

/**
 * Casts to [T] like a Java cast. Kotlin's `as` also checks for null, which adds up in code that runs for every draw or section.
 */
@Suppress("UNCHECKED_CAST", "NOTHING_TO_INLINE") // the caller vouches for the type, and the inlined body is a single checkcast
internal inline fun <T> Any?.uncheckedCast(): T = this as T
