package org.polyfrost.polydium.client.perf

import java.util.Locale
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import java.util.function.Supplier

object RenderPassStats {
    @JvmField val ENABLED: Boolean = java.lang.Boolean.getBoolean("polydium.passStats")

    private val LOGGER = LoggerFactory.getLogger("polydium/perf")
    private const val REPORT_NANOS = 5_000_000_000L
    private const val TOP = 15

    private val SPLITS: MutableMap<String, IntArray> = HashMap()

    private var lastReport = System.nanoTime()
    private var submits = 0
    private var begun = 0
    private var merged = 0

    @JvmStatic fun begun() {
        begun++
    }

    @JvmStatic fun merged() {
        merged++
    }

    @JvmStatic fun split(passLabel: Supplier<String>?) {
        val cause = StackWalker.getInstance().walk { frames ->
            var command: String? = null

            for (frame in Iterable(frames::iterator)) {
                val type = frame.className
                val method = frame.methodName

                if (method.contains("polydium\$") || type.endsWith("RenderPassStats"))
                    continue

                if (type.endsWith("VulkanCommandEncoder")) {
                    if (method != "commandBuffer" && method != "memoryBarrier")
                        command = method

                    continue
                }

                if (!type.startsWith("com.mojang."))
                    return@walk "$command <- ${simpleName(type)}.$method:${frame.lineNumber}"
            }

            "$command <- ?"
        }

        count("$cause after '${passLabel?.get()}'")
    }

    @JvmStatic fun refused(previous: Supplier<String>, next: Supplier<String>, reason: String) {
        count("refused ($reason): '${previous.get()}' -> '${next.get()}'")
    }

    @JvmStatic fun submit() {
        submits++

        val now = System.nanoTime()
        if (now - lastReport < REPORT_NANOS)
            return

        val report = StringBuilder(String.format(Locale.ROOT, "Vulkan passes per submit: %.1f begun, %.1f merged, over %d submits", begun.toDouble() / submits, merged.toDouble() / submits, submits))

        SPLITS.entries.stream()
            .sorted { a, b -> b.value[0] - a.value[0] }
            .limit(TOP.toLong())
            .forEach { entry -> report.append(String.format(Locale.ROOT, "%n  %6.2f/submit  %s", entry.value[0].toDouble() / submits, entry.key)) }

        LOGGER.info(report.toString())
        SPLITS.clear()

        lastReport = now
        submits = 0
        begun = 0
        merged = 0
    }

    @JvmStatic private fun count(key: String) {
        SPLITS.computeIfAbsent(key) { _ -> IntArray(1) }[0]++
    }

    @JvmStatic private fun simpleName(className: String): String = className.substring(className.lastIndexOf('.') + 1)
}
