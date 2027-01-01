package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.util.Arrays
import java.util.Collections
import java.util.Comparator
import java.util.Enumeration
import java.util.WeakHashMap
import java.util.concurrent.CompletableFuture
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

class ZipPackIndex private constructor(zipFile: ZipFile) {
    private val entries: Array<ZipEntry>
    private val names: Array<String>
    private val ordinals: IntArray

    init {
        val files = ArrayList<ZipEntry>()
        val all = zipFile.entries()
        while (all.hasMoreElements()) {
            val entry = all.nextElement()
            if (!entry.isDirectory) {
                files.add(entry)
            }
        }
        this.entries = files.toTypedArray()
        val order = Array(this.entries.size) { it }
        order.sortBy { this.entries[it].name }
        this.names = Array(order.size) { this.entries[order[it]].name }
        this.ordinals = order.toIntArray()
    }

    private fun withPrefix(prefix: String): Enumeration<ZipEntry> {
        var from = Arrays.binarySearch(this.names, prefix)
        if (from < 0) {
            from = -from - 1
        } else {
            while (from > 0 && this.names[from - 1] == prefix) {
                from--
            }
        }
        var to = from
        while (to < this.names.size && this.names[to].startsWith(prefix)) {
            to++
        }
        val matched = Arrays.copyOfRange(this.ordinals, from, to)
        Arrays.sort(matched)
        val result = ArrayList<ZipEntry>(matched.size)
        for (ordinal in matched) {
            result.add(this.entries[ordinal])
        }
        return Collections.enumeration(result)
    }

    companion object {
        private val INDEXES = Collections.synchronizedMap(WeakHashMap<ZipFile, ZipPackIndex>())

        @JvmStatic fun entries(zipFile: ZipFile, prefix: String): Enumeration<out ZipEntry> = INDEXES.computeIfAbsent(zipFile, ::ZipPackIndex).withPrefix(prefix)

        fun clear() {
            INDEXES.clear()
        }

        @JvmStatic fun clearWhenDone(reload: CompletableFuture<*>) {
            reload.whenComplete { _, _ -> clear() }
        }

        @JvmStatic fun main(args: Array<String>) {
            val file = Files.createTempFile("polydium-zipindex", ".zip")
            val paths = arrayOf("assets/", "assets/b/textures/z.png", "assets/a/textures/", "assets/a/textures/x.png", "pack.mcmeta",
                "assets/a/textures/Bad Name.png", "assets/a/textures2/y.png", "assets/a/textures/sub/￿.png", "assets/a/textures", "assets/a/textures/a.png")
            ZipOutputStream(Files.newOutputStream(file)).use { out ->
                for (path in paths) {
                    out.putNextEntry(ZipEntry(path))
                    out.closeEntry()
                }
            }
            ZipFile(file.toFile()).use { zipFile ->
                for (prefix in arrayOf("assets/a/textures/", "assets/a/", "assets/c/", "", "assets/a/textures/sub/", "pack.mcmeta")) {
                    val expected = ArrayList<String>()
                    for (entry in Collections.list(zipFile.entries())) {
                        if (!entry.isDirectory && entry.name.startsWith(prefix)) {
                            expected.add(entry.name)
                        }
                    }
                    val actual = ArrayList<String>()
                    for (entry in Collections.list(entries(zipFile, prefix))) {
                        actual.add(entry.name)
                    }
                    if (!expected.equals(actual)) {
                        throw AssertionError("$prefix: $expected != $actual")
                    }
                }
            }
            Files.delete(file)
            System.out.println("ZipPackIndex ok")
        }
    }
}
//?}
