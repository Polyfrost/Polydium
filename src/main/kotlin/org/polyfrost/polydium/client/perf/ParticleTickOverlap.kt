package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import net.minecraft.client.Camera
import net.minecraft.client.particle.Particle
import net.minecraft.client.particle.ParticleEngine
import net.minecraft.client.particle.ParticleRenderType
import net.minecraft.client.particle.PlayerCloudParticle
import net.minecraft.client.particle.VibrationSignalParticle
import net.minecraft.client.renderer.culling.Frustum
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.ParticlesRenderState
//?} else
/*import net.minecraft.client.renderer.state.ParticlesRenderState*/
import net.minecraft.util.RandomSource
import net.minecraft.util.profiling.Profiler
import net.minecraft.util.profiling.ProfilerFiller
import org.lwjgl.system.JNI
import org.lwjgl.system.Platform
import org.lwjgl.system.macosx.DynamicLinkLoader
import org.polyfrost.polydium.client.PolydiumToggles
import org.slf4j.LoggerFactory

import java.util.Collections
import java.lang.invoke.MethodHandle
import java.lang.invoke.MethodHandles
import java.lang.invoke.MethodType
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.ForkJoinWorkerThread
import java.util.concurrent.TimeUnit
import java.util.function.Supplier

object ParticleTickOverlap {
    fun interface Finisher {
        fun `polydium$finishTick`(futures: Array<CompletableFuture<*>>)
    }

    fun interface VanillaOnly {
        fun `polydium$vanillaOnly`(): Boolean
    }

    // Kotlin copies an array it spreads into varargs; the handle passes it as is
    private val ALL_OF: MethodHandle = MethodHandles.lookup().findStatic(CompletableFuture::class.java, "allOf", MethodType.methodType(CompletableFuture::class.java, CompletableFuture::class.java.arrayType())).asFixedArity()

    private var pending: Finisher? = null
    private var kept: Array<CompletableFuture<*>>? = null
    private var pendingFutures: Array<CompletableFuture<*>>? = null
    private var broken = false
    private var extractEngine: ParticleEngine? = null
    private var extractState: ParticlesRenderState? = null
    private var extractFrustum: Frustum? = null
    private var extractCamera: Camera? = null
    private var extractPartialTick = 0f

    private var pool: ForkJoinPool? = null

    private val launched: MutableList<CompletableFuture<*>> = ArrayList()

    @JvmStatic fun <U> supplyAsync(task: Supplier<U>): CompletableFuture<U> {
        var p: ForkJoinPool? = pool
        if (p == null)
            {
                p = ForkJoinPool(ForkJoinPool.getCommonPoolParallelism(), ::TickWorker, null, false)
                pool = p
            }
        val future = CompletableFuture.supplyAsync(task, p)
        launched.add(future)
        return future
    }

    @JvmStatic fun joinLaunched() {
        if (!launched.isEmpty())
            awaitWorkers()
    }

    @JvmStatic fun awaitWorkers() {
        launched.clear()
        val p = pool
        if (p != null)
            CompletableFuture.runAsync({ p.awaitQuiescence(Long.MAX_VALUE, TimeUnit.NANOSECONDS) }, p).join()
    }

    @JvmStatic fun isTickPool(p: ForkJoinPool?): Boolean = p === pool && p != null

    @JvmStatic fun workerRandom(level: RandomSource): RandomSource {
        val thread = Thread.currentThread()
        return if (thread is TickWorker) thread.random else level
    }

    private class TickWorker(pool: ForkJoinPool) : ForkJoinWorkerThread(null, pool, true) {
        val random: RandomSource = RandomSource.createThreadSafe()

        override fun onStart() {
            super.onStart()
            name = "Polydium Particle Tick $poolIndex"
            userInteractiveQos()
        }
    }

    private const val QOS_CLASS_USER_INTERACTIVE = 0x21

    @JvmStatic internal fun userInteractiveQos() {
        if (Platform.get() != Platform.MACOSX)
            return
        try {
            val fn = DynamicLinkLoader.dlsym(DynamicLinkLoader.RTLD_DEFAULT, "pthread_set_qos_class_self_np")
            if (fn != 0L)
                JNI.invokeI(QOS_CLASS_USER_INTERACTIVE, 0, fn)
        } catch (ignored: Throwable) {
            // best effort: a failure here only means the optional feature stays off
        }
    }

    @JvmStatic fun enabled(): Boolean = PolydiumToggles.particleTickOverlap && !broken

    @JvmStatic fun pending(): Boolean = pending != null

    @JvmStatic fun allOf(futures: Array<CompletableFuture<*>>, engine: Any): CompletableFuture<Void> {
        launched.clear()
        if (futures.size == 0 || pending != null || !enabled() || engine !is Finisher) {
            kept = null
            return (ALL_OF.invokeExact(futures) as CompletableFuture<*>).uncheckedCast()
        }
        kept = futures
        return CompletableFuture.completedFuture(null)
    }

    @JvmStatic fun <T> iterator(futures: List<T>, engine: Any): Iterator<T> {
        val deferred = kept
        if (deferred == null)
            return futures.iterator()
        kept = null
        pendingFutures = deferred
        pending = engine.uncheckedCast<Finisher>()
        val profiler = Profiler.get()
        repeat(deferred.size) {
            profiler.pop()
        }
        return Collections.emptyIterator()
    }

    @JvmStatic fun complete() {
        val engine = pending
        val futures = pendingFutures
        if (engine != null && futures != null) {
            pending = null
            pendingFutures = null
            engine.`polydium$finishTick`(futures)
        }
    }

    @JvmStatic fun deferExtract(engine: ParticleEngine, state: ParticlesRenderState, frustum: Frustum, camera: Camera, partialTick: Float): Boolean {
        if (pending == null || !PolydiumToggles.particleTickOverlap)
            return false
        extractEngine = engine
        extractState = state
        extractFrustum = frustum
        extractCamera = camera
        extractPartialTick = partialTick
        return true
    }

    @JvmStatic fun runDeferredExtract() {
        val engine = extractEngine
        val state = extractState
        val frustum = extractFrustum
        val camera = extractCamera
        if (engine != null && state != null && frustum != null && camera != null) {
            clearDeferredExtract()
            engine.extract(state, frustum, camera, extractPartialTick)
        }
    }

    @JvmStatic private fun clearDeferredExtract() {
        extractEngine = null
        extractState = null
        extractFrustum = null
        extractCamera = null
    }

    @JvmStatic fun frameStart() {
        clearDeferredExtract()
        complete()
    }

    @JvmStatic fun fail(t: Throwable) {
        broken = true
        awaitWorkers()
        LoggerFactory.getLogger("polydium/perf").error("Deferred Particle Core tick failed; joining it in the tick again", t)
    }

    @JvmStatic fun asyncSize(size: Int, group: Map.Entry<*, *>): Int = if (size > SINGLE_QUADS_ASYNC_MIN && group.key === ParticleRenderType.SINGLE_QUADS && vanillaOnly(group.value)) Int.MAX_VALUE else size

    @JvmStatic private fun vanillaOnly(group: Any?): Boolean = group is VanillaOnly && group.`polydium$vanillaOnly`()

    @JvmStatic fun vanilla(particle: Particle): Boolean = VANILLA.get(particle.javaClass)

    private val VANILLA: ClassValue<Boolean> = object : ClassValue<Boolean>() {
        override fun computeValue(type: Class<*>): Boolean {
            return type.name.startsWith("net.minecraft.")
                && !PlayerCloudParticle::class.java.isAssignableFrom(type)
                && !VibrationSignalParticle::class.java.isAssignableFrom(type)
        }
    }

    private const val SINGLE_QUADS_ASYNC_MIN = 64
}
//?}
