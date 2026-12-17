package org.polyfrost.polydium.client.perf;

//? if >= 1.21.10 {
import net.minecraft.client.Camera;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.culling.Frustum;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?}
import org.polyfrost.polydium.mixin.client.perf.QuadParticleRenderStateAccessor;
import org.polyfrost.polydium.mixin.client.perf.QuadParticleStorageAccessor;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.concurrent.atomic.AtomicInteger;

/** Splits a particle group's extraction into slices for worker threads, then joins their render states in slice order. */
public final class ParticleParallelExtract {
    private static final int MIN_PER_TASK = 1024;
    private static final int CHUNK = 512;
    private static final int MAX_CHUNKS = 32;
    private static final int WORKERS = Math.max(0, Math.min(Runtime.getRuntime().availableProcessors() - 2, 6));
    private static ForkJoinPool pool;

    private ParticleParallelExtract() {
    }

    /** Slices to cut this many particles into, the render thread's own included; below 2 extraction stays on the render thread. */
    public static int tasks(int particles) {
        return Math.min(particles / MIN_PER_TASK, WORKERS + 1);
    }

    /** Chunks to cut a parallel group into; several per thread, so a late worker leaves its share to the others. */
    public static int chunks(int particles) {
        return Math.max(2, Math.min(particles / CHUNK, MAX_CHUNKS));
    }

    /** Extracts shadow groups, each claimed once from a shared counter by whichever thread gets to it first. */
    public static final class Job implements Runnable {
        private final QuadParticleGroup[] shadows;
        private final int chunks;
        private final Frustum frustum;
        private final Camera camera;
        private final float partialTick;
        private final AtomicInteger next = new AtomicInteger(), finished = new AtomicInteger();
        public volatile Throwable failure;

        public Job(QuadParticleGroup[] shadows, int chunks, Frustum frustum, Camera camera, float partialTick) {
            this.shadows = shadows;
            this.chunks = chunks;
            this.frustum = frustum;
            this.camera = camera;
            this.partialTick = partialTick;
        }

        @Override
        public void run() {
            // A worker that wakes after every chunk is claimed finds none and returns; it never touches a later frame's shadows.
            for (int chunk; (chunk = this.next.getAndIncrement()) < this.chunks; ) {
                try {
                    this.shadows[chunk].extractRenderState(this.frustum, this.camera, this.partialTick);
                } catch (Throwable t) {
                    if (this.failure == null) this.failure = t;
                } finally {
                    this.finished.incrementAndGet();
                }
            }
        }

        /** Waits for chunks other threads claimed and are still extracting: at most about one chunk's time. */
        public void await() {
            for (int spins = 0; this.finished.get() < this.chunks; spins++) {
                if (spins < 4096) Thread.onSpinWait();
                else Thread.yield();
            }
        }
    }

    /**
     * Whether every particle is a vanilla class. A mod's particle may override extract or the methods it calls with code
     * that shares scratch state or needs the render thread, so groups holding one stay on the render thread.
     */
    public static boolean vanillaOnly(Iterable<?> particles) {
        Class<?> last = null;
        for (Object particle : particles) {
            Class<?> type = particle.getClass();
            if (type != last) {
                if (!VANILLA.get(type))
                    return false;
                last = type;
            }
        }
        return true;
    }

    private static final ClassValue<Boolean> VANILLA = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return type.getName().startsWith("net.minecraft.");
        }
    };

    public static ForkJoinPool pool() {
        ForkJoinPool p = pool;
        if (p == null)
            pool = p = new ForkJoinPool(WORKERS, Worker::new, null, false);
        return p;
    }

    private static final class Worker extends ForkJoinWorkerThread {
        Worker(ForkJoinPool pool) {
            super(null, pool, true);
            setName("Polydium Particle Extract " + getPoolIndex());
        }
    }

    /**
     * Appends every particle of {@code from} to {@code into}, layer by layer. Only each layer's first particle goes through
     * {@code add}; the rest are copied in bulk, so a mod hooking {@code QuadParticleRenderState.add} sees one call per
     * layer and slice (none in OneClient's pack does).
     */
    public static void append(QuadParticleRenderState from, QuadParticleRenderState into) {
        Map<Object, Object> intoLayers = ((QuadParticleRenderStateAccessor) into).polydium$layers();
        int added = 0;
        for (Map.Entry<Object, Object> layer : ((QuadParticleRenderStateAccessor) from).polydium$layers().entrySet()) {
            QuadParticleStorageAccessor src = (QuadParticleStorageAccessor) layer.getValue();
            int n = src.polydium$particleCount();
            if (n == 0)
                continue;
            float[] f = src.polydium$floatValues();
            int[] i = src.polydium$intValues();
            // The first particle goes through add(), which creates the layer's storage the vanilla way.
            into.add((SingleQuadParticle.Layer) layer.getKey(), f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], f[11], i[0], i[1]);
            QuadParticleStorageAccessor dst = (QuadParticleStorageAccessor) intoLayers.get(layer.getKey());
            int at = dst.polydium$particleCount(), total = at + n - 1;
            float[] df = dst.polydium$floatValues();
            int[] di = dst.polydium$intValues();
            if (total * 12 > df.length) {
                int capacity = Integer.highestOneBit(total - 1) << 1;
                dst.polydium$setFloatValues(df = Arrays.copyOf(df, capacity * 12));
                dst.polydium$setIntValues(di = Arrays.copyOf(di, capacity * 2));
                dst.polydium$setCapacity(capacity);
            }
            System.arraycopy(f, 12, df, at * 12, (n - 1) * 12);
            System.arraycopy(i, 2, di, at * 2, (n - 1) * 2);
            dst.polydium$setParticleCount(total);
            added += n - 1;
        }
        QuadParticleRenderStateAccessor count = (QuadParticleRenderStateAccessor) into;
        count.polydium$setParticleCount(count.polydium$particleCount() + added);
    }
}
//?}
