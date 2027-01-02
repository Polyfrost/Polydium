package org.polyfrost.polydium.client.perf.gpuprofile

import com.google.gson.GsonBuilder
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import it.unimi.dsi.fastutil.longs.LongArrayList
import net.fabricmc.loader.api.FabricLoader

import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Arrays
import java.util.Comparator
import java.util.Locale
import java.util.StringJoiner
import java.time.ZoneId

internal object GpuProfileReport {
    private const val TOP_ROWS = 80
    internal const val UNATTRIBUTED = "(unattributed)"
    private val FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    @JvmRecord internal data class Row(val pass: String, val label: String, val namespace: String, val avgMs: Double, val share: Double, val maxMs: Double, val callsPerFrame: Double, val drawsPerFrame: Double)

    @JvmStatic internal fun write(session: GpuProfileSession, labels: List<String>, keyParts: List<LongArray>): String {
        val frames = Math.max(1, session.frames)

        val measuredMs = avgMs(session.measured)

        if (session.frames == 0)
            return String.format(Locale.ROOT, "GPU profile failed: no frame's GPU timestamps became available (%d recorded, %d skipped). " +
                "No report was written.", session.recordedFrames, session.skippedFrames)

        if (session.samples == 0)
            return String.format(Locale.ROOT, "GPU profile failed: %d frames read back, but no GPU call was timed in any of them. " +
                "No profiler hook saw a draw on this renderer. No report was written.", session.frames)

        if (measuredMs == 0.0 && percentileMs(session.gpuSpans, 1.0) == 0.0)
            return String.format(Locale.ROOT, "GPU profile failed: %d frames read back, but every GPU timestamp was zero (%s, %s). " +
                "This driver does not report usable GPU timings. No report was written.", session.frames, session.environment["gpu"], session.environment["driver"])

        val byKey = rows(session.byKey, frames, measuredMs, { id -> labels[keyParts[id][0].toInt()] },
            { id -> labels[keyParts[id][1].toInt()] }, session.passLevel)
        val byPass = if (session.passGroups.isEmpty()) rows(session.byPass, frames, measuredMs, labels::get, { _ -> "" }, false)
        else groupedPasses(session, frames, measuredMs, labels)
        val byMod = byNamespace(byKey, measuredMs)

        val dir = FabricLoader.getInstance().gameDir.resolve("polydium").resolve("gpu-profiles")

        Files.createDirectories(dir)

        val stem = "gpu-${LocalDateTime.now(ZoneId.systemDefault()).format(FILE_TIME)}"
        val text = dir.resolve("$stem.txt")

        Files.writeString(text, text(session, measuredMs, byPass, byKey, byMod), StandardCharsets.UTF_8)
        Files.writeString(dir.resolve("$stem.json"), json(session, measuredMs, byPass, byKey, byMod), StandardCharsets.UTF_8)

        val summary = StringBuilder()

        summary.append(String.format(Locale.ROOT, "GPU profile: %d frames, measured GPU work %.2f ms/frame, first-to-last stamp span %.2f ms " +
            "(p99 %.2f, includes GPU idle), present call time %.2f ms", session.frames, measuredMs, avgMs(session.gpuSpans), percentileMs(session.gpuSpans, 0.99), avgMs(session.presentWaits)))

        if (session.passLevel)
            summary.append("\nApple GPU: times are per render pass; per-pipeline rows are not per-draw.")

        for (i in 0 until Math.min(5, byPass.size)) {
            val row = byPass[i]

            summary.append(String.format(Locale.ROOT, "\n  %5.2f ms  %4.1f%%  %s", row.avgMs, row.share, row.pass))
        }

        summary.append("\nSaved to ").append(text.toAbsolutePath())

        return summary.toString()
    }

    internal fun interface Name {
        fun of(id: Int): String
    }

    @JvmStatic internal fun rows(totals: GpuProfileSession.Totals, frames: Int, measuredMs: Double, pass: Name, label: Name, passLevel: Boolean): List<Row> {
        val rows = ArrayList<Row>()

        for (id in 0 until totals.size()) {
            if (totals.calls[id] == 0L)
                continue

            val labelName = label.of(id)
            val avg = totals.nanos[id] / 1e6 / frames
            val namespace = if (passLevel && labelName == GpuProfiler.PASS_BEGIN_NAME) UNATTRIBUTED else namespace(pass.of(id), labelName)

            rows.add(Row(pass.of(id), labelName, namespace, avg, share(avg, measuredMs),
                totals.maxFrameNanos[id] / 1e6, totals.calls[id].toDouble() / frames, totals.draws[id].toDouble() / frames))
        }

        rows.sortByDescending { it.avgMs }

        return rows
    }

    @JvmStatic internal fun groupedPasses(session: GpuProfileSession, frames: Int, measuredMs: Double, labels: List<String>): List<Row> {
        val totals = session.byPass
        val groups = LinkedHashMap<Int, MutableList<Int>>()

        for (id in 0 until totals.size()) {
            if (totals.calls[id] != 0L)
                groups.computeIfAbsent(session.passGroup(id)) { _ -> ArrayList() }.add(id)
        }

        val rows = ArrayList<Row>()

        groups.forEach { root, members ->
            var nanos = 0L
            var calls = 0L
            var draws = 0L
            val name = StringJoiner(" + ")

            members.sortBy { it != root }

            for (id in members) {
                nanos += totals.nanos[id]
                calls += totals.calls[id]
                draws += totals.draws[id]
                name.add(labels[id])
            }

            val avg = nanos / 1e6 / frames

            rows.add(Row(name.toString(), "", namespace(labels[root], ""), avg, share(avg, measuredMs),
                if (members.size == 1) totals.maxFrameNanos[members[0]] / 1e6 else Double.NaN, calls.toDouble() / frames, draws.toDouble() / frames))
        }
        rows.sortByDescending { it.avgMs }

        return rows
    }

    @JvmStatic private fun byNamespace(byKey: List<Row>, measuredMs: Double): List<Row> {
        val sums = LinkedHashMap<String, DoubleArray>()

        for (row in byKey) {
            val sum = sums.computeIfAbsent(row.namespace) { _ -> DoubleArray(3) }

            sum[0] += row.avgMs
            sum[1] += row.callsPerFrame
            sum[2] += row.drawsPerFrame
        }

        val rows = ArrayList<Row>()

        sums.forEach { namespace, sum -> rows.add(Row("", "", namespace, sum[0], share(sum[0], measuredMs), Double.NaN, sum[1], sum[2])) }
        rows.sortByDescending { it.avgMs }

        return rows
    }

    @JvmStatic internal fun namespace(pass: String, initialLabel: String): String {
        var label = initialLabel
        if (label.startsWith("shader "))
            label = label.substring("shader ".length)

        var colon = label.indexOf(':')

        if (colon > 0 && label.indexOf(' ') < 0)
            return label.substring(0, colon)

        colon = pass.indexOf(':')

        if (colon > 0 && pass.indexOf(' ') < 0)
            return pass.substring(0, colon)

        return if (pass == "command encoder") "command encoder" else "minecraft"
    }

    @JvmStatic private fun share(ms: Double, measuredMs: Double): Double = if (measuredMs <= 0) 0.0 else ms * 100.0 / measuredMs

    @JvmStatic internal fun avgMs(values: LongArrayList): Double {
        if (values.isEmpty())
            return 0.0

        var sum = 0.0

        for (i in values.indices)
            sum += values.getLong(i)

        return sum / values.size / 1e6
    }

    @JvmStatic internal fun percentileMs(values: LongArrayList, percentile: Double): Double {
        if (values.isEmpty())
            return 0.0

        val sorted = values.toLongArray()

        Arrays.sort(sorted)

        val index = Math.min((sorted.size - 1).toDouble(), Math.ceil(percentile * sorted.size) - 1).toInt()

        return sorted[Math.max(0, index)] / 1e6
    }

    @JvmStatic private fun text(session: GpuProfileSession, measuredMs: Double, byPass: List<Row>, byKey: List<Row>, byMod: List<Row>): String {
        val out = StringBuilder()

        out.append("Polydium GPU profile\n")
        out.append("====================\n")
        session.environment.forEach { key, value -> out.append(String.format(Locale.ROOT, "%-12s %s%n", key, value)) }
        out.append(String.format(Locale.ROOT, "%-12s %d s requested, %d frames read back (%d recorded, %d skipped, %d never became readable, %d over %d samples)%n", "capture", session.request.seconds, session.frames, session.recordedFrames, session.skippedFrames, session.lostFrames, session.overflowFrames, GpuProfiler.SAMPLES_PER_FRAME))
        out.append('\n')

        val cpuMs = avgMs(session.allCpuFrames)
        val spanMs = avgMs(session.gpuSpans)

        out.append("Frame                      avg      p50      p99      max\n")
        out.append(stats("CPU frame time", session.cpuFrames))
        out.append(stats("GPU frame span", session.gpuSpans))
        out.append(stats("GPU in measured calls", session.measured))
        out.append(stats("Present call time", session.presentWaits))
        out.append(String.format(Locale.ROOT, "%nPresent call time is wall time spent inside swapchain acquire and present (vkAcquireNextImageKHR,%n" +
            "vkQueuePresentKHR, or the GL buffer swap), per frame in the capture, skipped frames included. It covers vsync and%n" +
            "compositor waits, but also driver work and scheduling inside those calls.%n"))
        out.append("Presented on: ").append(presentThreads(session)).append('\n')
        out.append(String.format(Locale.ROOT, "Incomplete present waits: %d frames, whose present was still running %d frames later; " +
            "they count only the wait seen by then.%n", session.incompletePresentFrames, GpuProfiler.PRESENT_FRAMES))
        out.append(String.format(Locale.ROOT, "%nAverage FPS %.1f. Measured calls cover %.1f%% of the GPU span; the rest is GPU idle time between " +
            "submissions plus work no hook saw.%n%n", if (cpuMs > 0) 1000.0 / cpuMs else 0.0, if (spanMs > 0) measuredMs * 100 / spanMs else 0.0))

        table(out, "By render pass", byPass, false, Int.MAX_VALUE)
        table(out, "By mod (pipeline namespace)", byMod, false, Int.MAX_VALUE)
        table(out, "By render pass and pipeline", byKey, true, TOP_ROWS)

        out.append("Notes\n")
        out.append("- ms are averages per frame over every frame read back, including frames where the row did not run.\n")
        out.append("- % is the share of time spent in measured calls, not of the whole frame.\n")
        out.append("- Each call is bracketed by two timestamps. A timestamp is written once all earlier work has finished, but it does not\n")
        out.append("  hold back later work, so calls do not run in isolation. The next call can start inside a bracket; that part of it\n")
        out.append("  is charged to the earlier call, which then reads high while the next one reads low.\n")
        out.append("- A drawMultipleIndexed, multi-draw, indirect draw or Sodium multi-draw counts as one call; the draws column counts the\n")
        out.append("  draws inside it.\n")
        out.append("- Attachment clears run when a render pass begins and are charged to its \"${GpuProfiler.PASS_BEGIN_NAME}\" row. Clears the\n")
        out.append("  Vulkan backend defers land in that row of the pass they were folded into, or in a later clear.\n")

        if (session.passLevel) {
            out.append("- This GPU resolves timestamps only at Metal encoder boundaries, so each call is charged the time since the previous\n")
            out.append("  call ended. A render pass's \"${GpuProfiler.PASS_BEGIN_NAME}\" row carries the whole pass and its draws read about 0.\n")
            out.append("  Trust the render pass table. Idle GPU time lands in the next call.\n")
            out.append("- A pass's draws can come from any mod, so the by-mod table charges its \"${GpuProfiler.PASS_BEGIN_NAME}\" row\n")
            out.append("  to $UNATTRIBUTED.\n")
            out.append("- Passes Polydium continued in one Vulkan render pass share one Metal encoder, whose time all lands in the first.\n")
            out.append("  The render pass table joins them into one row, named \"first + continued\", with no max ms.\n")
            out.append("  Joins are by name over the whole capture, so a row can also combine passes that never shared a render\n")
            out.append("  pass, only each shared one with a common pass at some point.\n")
        }

        return out.toString()
    }

    @JvmStatic private fun presentThreads(session: GpuProfileSession): String {
        if (session.presentThreads.isEmpty())
            return "(no present seen)"

        val out = StringBuilder()

        session.presentThreads.forEach { thread, count ->
            if (out.isNotEmpty())
                out.append(", ")

            out.append(String.format(Locale.ROOT, "%s (%d frames)", thread, count))
        }

        return out.toString()
    }

    @JvmStatic private fun stats(name: String, values: LongArrayList): String {
        var max = 0L

        for (i in values.indices)
            max = Math.max(max, values.getLong(i))

        return String.format(Locale.ROOT, "%-24s %6.2f   %6.2f   %6.2f   %6.2f ms%n", name, avgMs(values), percentileMs(values, 0.5), percentileMs(values, 0.99), max / 1e6)
    }

    @JvmStatic private fun table(out: StringBuilder, title: String, rows: List<Row>, withLabel: Boolean, limit: Int) {
        out.append(title).append('\n')
        out.append("    ms/frame   share   max ms  calls/f  draws/f  name\n")

        for (i in 0 until Math.min(limit, rows.size)) {
            val row = rows[i]
            val name = if (row.pass.isEmpty()) row.namespace else if (withLabel) "${row.pass}  >  ${row.label}" else row.pass

            out.append(String.format(Locale.ROOT, "    %8.3f  %5.1f%%  %7s  %7.1f  %7.1f  %s%n", row.avgMs, row.share, if (java.lang.Double.isNaN(row.maxMs)) "-" else String.format(Locale.ROOT, "%.2f", row.maxMs), row.callsPerFrame, row.drawsPerFrame, name))
        }

        if (rows.size > limit)
            out.append(String.format(Locale.ROOT, "    ... %d more rows in the JSON report%n", rows.size - limit))

        out.append('\n')
    }

    @JvmStatic private fun json(session: GpuProfileSession, measuredMs: Double, byPass: List<Row>, byKey: List<Row>, byMod: List<Row>): String {
        val root = JsonObject()
        val env = JsonObject()

        session.environment.forEach(env::addProperty)
        root.add("environment", env)
        root.addProperty("requestedSeconds", session.request.seconds)
        root.addProperty("frames", session.frames)
        root.addProperty("recordedFrames", session.recordedFrames)
        root.addProperty("skippedFrames", session.skippedFrames)
        root.addProperty("lostFrames", session.lostFrames)
        root.addProperty("overflowFrames", session.overflowFrames)
        root.addProperty("samplesPerFrame", GpuProfiler.SAMPLES_PER_FRAME)
        root.add("cpuFrameMs", series(session.cpuFrames))
        root.add("gpuSpanMs", series(session.gpuSpans))
        root.add("measuredMs", series(session.measured))
        root.add("presentWaitMs", series(session.presentWaits))

        val threads = JsonObject()

        session.presentThreads.forEach(threads::addProperty)
        root.add("presentThreads", threads)
        root.addProperty("incompletePresentFrames", session.incompletePresentFrames)
        root.addProperty("measuredAvgMs", measuredMs)
        root.add("byPass", rows(byPass))
        root.add("byMod", rows(byMod))
        root.add("byPassAndPipeline", rows(byKey))

        return GsonBuilder().setPrettyPrinting().serializeSpecialFloatingPointValues().create().toJson(root)
    }

    @JvmStatic private fun series(values: LongArrayList): JsonObject {
        val stats = JsonObject()

        stats.addProperty("avg", avgMs(values))
        stats.addProperty("p50", percentileMs(values, 0.5))
        stats.addProperty("p99", percentileMs(values, 0.99))
        stats.addProperty("max", percentileMs(values, 1.0))

        val all = JsonArray()

        for (i in values.indices)
            all.add(values.getLong(i) / 1e6)

        stats.add("frames", all)

        return stats
    }

    @JvmStatic private fun rows(rows: List<Row>): JsonArray {
        val array = JsonArray()

        for (row in rows) {
            val `object` = JsonObject()

            if (!row.pass.isEmpty())
                `object`.addProperty("pass", row.pass)

            if (!row.label.isEmpty())
                `object`.addProperty("pipeline", row.label)

            `object`.addProperty("namespace", row.namespace)
            `object`.addProperty("avgMs", row.avgMs)
            `object`.addProperty("share", row.share)

            if (!java.lang.Double.isNaN(row.maxMs))
                `object`.addProperty("maxFrameMs", row.maxMs)

            `object`.addProperty("callsPerFrame", row.callsPerFrame)
            `object`.addProperty("drawsPerFrame", row.drawsPerFrame)
            array.add(`object`)
        }

        return array
    }
}
