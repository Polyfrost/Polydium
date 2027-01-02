package org.polyfrost.polydium.test

import com.mojang.datafixers.DataFixer
import net.minecraft.SharedConstants
import net.minecraft.client.Minecraft
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtUtils
import net.minecraft.server.Bootstrap
import net.minecraft.util.datafix.DataFixers
import net.minecraft.world.level.ChunkPos
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.polyfrost.polydium.compat.BobbyMergeCopy
import sun.misc.Unsafe
import java.io.EOFException
import java.io.IOException
import java.lang.reflect.Method
import java.nio.file.AccessDeniedException
import java.nio.file.Files
import java.nio.file.Path
import java.util.Optional
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.locks.ReentrantReadWriteLock
import java.util.zip.ZipException
import kotlin.io.path.isRegularFile
import kotlin.streams.asSequence

class BobbyMergeTest {
    @TempDir
    lateinit var directory: Path

    private val cache: Path get() = directory.resolve("cache")

    @BeforeEach
    fun createClient() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        val unsafe = Unsafe::class.java.getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as Unsafe
        val client = unsafe.allocateInstance(Minecraft::class.java)
        setClientField(Thread::class.java, client, Thread.currentThread())
        setClientField(DataFixer::class.java, client, DataFixers.getDataFixer())
        setClientField(Minecraft::class.java, null, client)
        bobby("Bobby").getConstructor().newInstance()
    }

    @AfterEach
    fun removeClient() {
        closeAll()
        setClientField(Minecraft::class.java, null, null)
    }

    @Test
    fun keepsChunksTheTargetNeverSaved() {
        val session1 = open()
        for (x in listOf(0, 1, 2, 3, 40)) receive(session1, 1, x)
        save(session1, 1, 0, age = 100, marker = 1)
        save(session1, 1, 1, age = 100, marker = 1)
        save(session1, 1, 2, age = 300, marker = 1)
        save(session1, 1, 40, age = 100, marker = 1)
        closeAll()

        val session2 = open()
        for (x in listOf(0, 1, 2, 3, 40)) receive(session2, 2, x)
        save(session2, 2, 1, age = 200, marker = 2)
        save(session2, 2, 2, age = 200, marker = 2)
        closeAll()

        val session3 = open()
        receive(session3, 3, 0)
        save(session3, 3, 0, age = 400, marker = 3)
        assertEquals(setOf("1", "2", "3"), worldFolders())
        merge(session3, 1, 2)
        runUntilMerged(session3, 1)
        closeAll()

        assertEquals(setOf("2", "3"), worldFolders())
        assertEquals(setOf("r.0.0.mca", "r.1.0.mca"), regionFiles("2"))
        assertEquals(setOf("r.0.0.mca"), regionFiles("3"))
        val merged = open()
        assertEquals(1, marker(merged, 2, 0))
        assertEquals(2, marker(merged, 2, 1))
        assertEquals(1, marker(merged, 2, 2))
        assertEquals(null, marker(merged, 2, 3))
        assertEquals(1, marker(merged, 2, 40))
        assertEquals(3, marker(merged, 3, 0))
    }

    @Test
    fun keepsTheNewerSaveWhenTheSourceOnlyListsANewerAge() {
        val session1 = open()
        receive(session1, 1, 0)
        save(session1, 1, 0, age = 100, marker = 1)
        closeAll()

        val session2 = open()
        receive(session2, 2, 0)
        save(session2, 2, 0, age = 200, marker = 2)
        closeAll()

        val session3 = open()
        receive(session3, 1, 0, fingerprint = 5)
        merge(session3, 1, 2)
        runUntilMerged(session3, 1)
        closeAll()

        assertEquals(2, marker(open(), 2, 0))
    }

    @Test
    fun keepsChunksWithoutAnAge() {
        for (world in 1..3) {
            val session = open()
            receive(session, world, if (world == 1) 0 else world)
            save(session, world, if (world == 1) 0 else world, age = if (world == 1) null else 100, marker = world)
            closeAll()
        }
        // without this file, Bobby doesn't know the age of the region's chunks
        Files.list(cache.resolve("1")).use { files -> files.filter { it.toString().endsWith(".meta") }.forEach(Files::delete) }

        for ((source, target) in listOf(1 to 2, 2 to 3)) {
            val session = open()
            merge(session, source, target)
            runUntilMerged(session, source)
            closeAll()
            assertEquals(1, marker(open(), target, 0))
            closeAll()
        }
    }

    @Test
    fun listsEveryChunkTheTargetHasSaved() {
        assertEquals(300, BobbyMergeCopy.ageToList(age = 300, targetAge = 0, kept = true))
        assertEquals(0, BobbyMergeCopy.ageToList(age = 300, targetAge = 200, kept = true))
        assertEquals(1, BobbyMergeCopy.ageToList(age = 0, targetAge = 0, kept = false))
        assertEquals(300, BobbyMergeCopy.ageToList(age = 300, targetAge = -1, kept = false))
    }

    @Test
    fun waitsForSavesQueuedBeforeTheMerge() {
        val session1 = open()
        receive(session1, 1, 0)
        receive(session1, 1, 1)
        save(session1, 1, 0, age = 100, marker = 1)
        closeAll()

        val session2 = open()
        val blocker = CountDownLatch(1)
        val saves = bobby("FakeChunkManager").getDeclaredField("saveExecutor").apply { isAccessible = true }.get(null) as ExecutorService
        val storage = storage(session2, 1)
        saves.execute {
            blocker.await()
            save(storage, 1, age = 200, marker = 1)
        }
        merge(session2, 1, 2)
        repeat(100) {
            update(session2)
            Thread.sleep(5)
        }
        blocker.countDown()
        runUntilMerged(session2, 1)
        closeAll()

        assertEquals(setOf("2"), worldFolders())
        val merged = open()
        assertEquals(1, marker(merged, 2, 0))
        assertEquals(1, marker(merged, 2, 1))
    }

    @Test
    fun onlySkipsChunksThatAreCorrupt() {
        fun skips(error: Throwable): Boolean {
            val read = CompletableFuture.failedFuture<Optional<CompoundTag>>(error).thenApply { it }
            return !BobbyMergeCopy.corruptAsMissing(read).isCompletedExceptionally
        }
        for (error in listOf(EOFException(), ZipException(), IllegalStateException())) assertTrue(skips(error)) { "$error" }
        for (error in listOf(AccessDeniedException("r.0.0.mca"), IOException(), CancellationException(), OutOfMemoryError())) assertFalse(skips(error)) { "$error" }
    }

    @Test
    fun keepsChunksOfARegionWithDamagedMetadata() {
        val session1 = open()
        for (x in listOf(0, 1)) receive(session1, 1, x)
        save(session1, 1, 0, age = 100, marker = 1)
        save(session1, 1, 1, age = 100, marker = 1)
        closeAll()
        cutShort("1/r.0.0.meta")

        val session2 = open()
        receive(session2, 2, 0)
        save(session2, 2, 0, age = 200, marker = 2)
        merge(session2, 1, 2)
        runUntilMerged(session2, 1)
        closeAll()

        val merged = open()
        assertEquals(2, marker(merged, 2, 0))
        assertEquals(1, marker(merged, 2, 1))
    }

    @Test
    fun keepsNewerChunksWhenTheTargetMetadataIsDamaged() {
        val session1 = open()
        for (x in listOf(0, 1)) receive(session1, 1, x)
        for (x in listOf(0, 1)) save(session1, 1, x, age = 100, marker = 1)
        closeAll()

        val session2 = open()
        for (x in listOf(0, 1)) receive(session2, 2, x)
        save(session2, 2, 0, age = 200, marker = 2)
        save(session2, 2, 1, age = 50, marker = 2)
        closeAll()
        cutShort("2/r.0.0.meta")

        val session3 = open()
        merge(session3, 1, 2)
        runUntilMerged(session3, 1)
        closeAll()

        val merged = open()
        assertEquals(2, marker(merged, 2, 0))
        assertEquals(1, marker(merged, 2, 1))
    }

    @Test
    fun ignoresADamagedWorldList() {
        val session1 = open()
        receive(session1, 1, 0)
        save(session1, 1, 0, age = 100, marker = 1)
        closeAll()

        val session2 = open()
        val read = method(bobby("Worlds"), "readFromDisk")
        assertNotNull(read.invoke(session2))
        cutShort("worlds.meta")
        assertNull(read.invoke(session2))
    }

    private fun cutShort(file: String) {
        val path = cache.resolve(file)
        Files.write(path, Files.readAllBytes(path).let { it.copyOf(it.size / 2) })
    }

    private fun open(): Any = bobby("Worlds").getMethod("getFor", Path::class.java).invoke(null, cache)

    private fun closeAll() {
        bobby("Worlds").getMethod("closeAll").invoke(null)
        bobby("FakeChunkStorage").getMethod("closeAll").invoke(null)
    }

    private fun receive(worlds: Any, world: Int, x: Int, fingerprint: Long = 1000L + x) {
        lock(worlds) { method(bobby("Worlds\$World"), "setFingerprint").invoke(world(worlds, world), ChunkPos(x, 0), fingerprint) }
        Thread.sleep(2)
        update(worlds)
    }

    private fun save(worlds: Any, world: Int, x: Int, age: Long?, marker: Int) {
        save(storage(worlds, world), x, age, marker)
        (method(bobby("Worlds"), "saveAll").invoke(worlds) as CompletableFuture<*>?)?.join()
    }

    private fun save(storage: Any, x: Int, age: Long?, marker: Int) {
        val chunk = NbtUtils.addCurrentDataVersion(CompoundTag())
        age?.let { chunk.putLong("age", it) }
        chunk.putInt("marker", marker)
        method(bobby("FakeChunkStorage"), "save").invoke(storage, ChunkPos(x, 0), chunk)
    }

    private fun marker(worlds: Any, world: Int, x: Int): Int? {
        val loadTag = bobby("FakeChunkStorage").getMethod("loadTag", ChunkPos::class.java)
        val chunk = (loadTag.invoke(storage(worlds, world), ChunkPos(x, 0)) as CompletableFuture<*>).join() as Optional<*>
        return chunk.map { (it as CompoundTag).get("marker").toString().toInt() }.orElse(null)
    }

    private fun merge(worlds: Any, source: Int, target: Int) {
        lock(worlds) { method(bobby("Worlds"), "merge").invoke(worlds, world(worlds, source), world(worlds, target)) }
    }

    private fun runUntilMerged(worlds: Any, source: Int) {
        val deadline = System.nanoTime() + 20_000_000_000
        while (world(worlds, source) != null) {
            assertTrue(System.nanoTime() < deadline, "The merge did not finish")
            update(worlds)
            Thread.sleep(5)
        }
    }

    private fun update(worlds: Any) {
        method(bobby("Worlds"), "update").invoke(worlds)
    }

    private fun lock(worlds: Any, action: () -> Unit) {
        val lock = field(worlds, "lock") as ReentrantReadWriteLock
        lock.writeLock().lock()
        try {
            action()
        } finally {
            lock.writeLock().unlock()
        }
    }

    private fun world(worlds: Any, id: Int): Any? = (field(worlds, "worlds") as Map<*, *>)[id]

    private fun storage(worlds: Any, world: Int): Any = field(world(worlds, world)!!, "storage")

    private fun worldFolders(): Set<String> = names(cache) { Files.isDirectory(it) }

    private fun regionFiles(world: String): Set<String> = names(cache.resolve(world)) { it.isRegularFile() && it.toString().endsWith(".mca") }

    private fun names(folder: Path, filter: (Path) -> Boolean): Set<String> =
        Files.list(folder).use { files -> files.asSequence().filter(filter).map { it.fileName.toString() }.toSet() }

    private fun bobby(name: String): Class<*> = Class.forName("de.johni0702.minecraft.bobby.$name")

    private fun method(owner: Class<*>, name: String): Method =
        owner.declaredMethods.first { it.name == name && !it.isSynthetic }.apply { isAccessible = true }

    private fun field(owner: Any, name: String): Any = owner.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(owner)

    private fun setClientField(type: Class<*>, client: Any?, value: Any?) {
        Minecraft::class.java.declaredFields.first { it.type == type }.apply { isAccessible = true }.set(client, value)
    }
}
