package org.polyfrost.polydium.client.perf;

//? if >= 1.21.10 {
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.culling.Frustum;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?}
import org.polyfrost.polydium.compat.IrisParticleIds;
import org.polyfrost.polydium.compat.Mods;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.polyfrost.polydium.mixin.client.perf.ParticleGroupAccessor;
import org.polyfrost.polydium.mixin.client.perf.QuadParticleRenderStateAccessor;
import org.polyfrost.polydium.mixin.client.perf.QuadParticleStorageAccessor;
import org.slf4j.LoggerFactory;

import java.util.AbstractQueue;
import java.util.Arrays;
import java.util.Iterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.stream.Stream;

/** Splits a particle group's extraction into slices for worker threads, then joins their render states in slice order. */
public final class ParticleParallelExtract {
    private static final int MIN_PER_TASK = 1024;
    private static final int CHUNK = 512;
    private static final int MAX_CHUNKS = 32;
    public static final int WORKERS = Math.max(0, Math.min(Runtime.getRuntime().availableProcessors() - 2, 6));
    private static ForkJoinPool pool;

    private ParticleParallelExtract() {
    }

    /** Slices to cut this many particles into, the render thread's own included; below 2 extraction stays on the render thread. */
    public static int tasks(int particles) {
        return Math.min(particles / MIN_PER_TASK, WORKERS + 1);
    }

    public static int chunks(int particles) {
        return Math.max(2, Math.min(particles / CHUNK, MAX_CHUNKS));
    }

    private static final String JOINS = "org.polyfrost.polydium.mixin.client.perf.MixinParticleExtractJoin";
    // Overlap needs none of the join mixins switched off (-Dpolydium.disable) or standing down. AsyncParticles handles failures inside
    // the extraction call, so no worker may still be running after it.
    private static final boolean MAY_OVERLAP = !Mods.loaded("asyncparticles") && Stream.of(JOINS, JOINS + "Engine", JOINS + "Group")
            .noneMatch(name -> PolydiumMixinPlugin.isDisabled(name) || PolydiumMixinPlugin.standsDown(name));

    // A job whose workers may still be extracting. Render thread only.
    private static Job pending;
    // The submit, dispatch, tick, level change and clear joins each have to be seen running on the render thread before
    // any job is left running. All but the submit join are optional injections, so a missing one only keeps overlap off.
    // Entering a world runs the level change and clear joins, before there are particles to extract.
    private static final ParticleExtractJoins SEEN = new ParticleExtractJoins();

    /** Whether a job may be left running past extraction: only once every join is known to be in place. */
    public static boolean mayOverlap() {
        //? if >= 26.1 && < 26.2 {
        /*// Here a shader pack makes Iris cull the terrain again before the submit, and the workers ask Sodium what is visible
        if (IrisShaders.packInUse())
            return false;
        *///?}
        return MAY_OVERLAP && SEEN.allSeen();
    }

    public static void leavePending(Job job) {
        pending = job;
    }

    /**
     * Called where the particles' render state is about to be read, or the particles are about to change: finishes and
     * appends a job left running. Like {@link #finishPending}, a call from another thread does nothing and doesn't count.
     */
    public static void joining(ParticleExtractJoins.Join join) {
        if (RenderSystem.isOnRenderThread()) {
            SEEN.seen(join);
            finishPending();
        }
    }

    /**
     * Like {@link #joining}, where the level changes: its particles go away, so a job that failed must not stop that. One
     * can still be left here after a frame ran out of memory, when the game disconnects without another level frame.
     */
    public static void joiningToDrop(ParticleExtractJoins.Join join) {
        try {
            joining(join);
        } catch (Throwable t) {
            LoggerFactory.getLogger("polydium/perf").warn("Dropped a failed particle extraction at a level change", t);
        }
    }

    /**
     * Called before the engine extracts each group. A group from outside the game might read what a running job reads or
     * writes, so the job is finished first; vanilla's other groups (item pickups, the elder guardian) build states of their own.
     */
    public static void dispatching(Object group) {
        if (RenderSystem.isOnRenderThread()) {
            SEEN.seen(ParticleExtractJoins.Join.DISPATCH);
        }
        if (pending != null && !VANILLA.get(group.getClass())) {
            finishPending();
        }
    }

    /** Finishes a job left running, if any. Only the render thread owns it; a call from elsewhere does nothing. */
    public static void finishPending() {
        Job job = pending;
        if (job != null && RenderSystem.isOnRenderThread()) {
            pending = null;
            job.finish();
        }
    }

    /** Extracts shadow groups into their own states, then appends those to the real group's state in slice order. */
    public static final class Job extends ParticleExtractJob {
        private final QuadParticleGroup[] shadows;
        private final QuadParticleRenderState[] states;
        private final int chunks;
        private final QuadParticleRenderState into;
        private final Frustum frustum;
        private final Camera camera;
        private final float partialTick;
        private final Object[] snapshot;
        private final int snapshotSize;

        public Job(QuadParticleGroup[] shadows, QuadParticleRenderState[] states, int chunks, QuadParticleRenderState into,
                   Frustum frustum, Camera camera, float partialTick, Object[] snapshot, int snapshotSize) {
            super(chunks);
            this.shadows = shadows;
            this.states = states;
            this.chunks = chunks;
            this.into = into;
            this.frustum = frustum;
            this.camera = camera;
            this.partialTick = partialTick;
            this.snapshot = snapshot;
            this.snapshotSize = snapshotSize;
        }

        @Override
        protected void extract(int chunk) {
            this.shadows[chunk].extractRenderState(this.frustum, this.camera, this.partialTick);
        }

        @Override
        protected void append(int chunk) {
            ParticleParallelExtract.append(this.states[chunk], this.into);
        }

        @Override
        protected void discard() {
            this.into.clear();
        }

        @Override
        protected void cleanup() {
            for (int t = 0; t < this.chunks; t++) {
                ((ParticleGroupAccessor) this.shadows[t]).polydium$particles().clear();
                this.states[t].clear();
            }
            if (this.snapshot != null) {
                Arrays.fill(this.snapshot, 0, this.snapshotSize, null); // don't keep dead particles reachable
            }
        }
    }

    /**
     * A shadow group's particles as a range of the real group's particles, copied once into an array: handing each shadow
     * its share costs one bulk copy instead of an add per particle. Read-only; clear empties it.
     */
    public static final class Slice extends AbstractQueue<Object> {
        private static final Object[] NONE = new Object[0];
        private Object[] items = NONE;
        private int from, to;

        public void set(Object[] items, int from, int to) {
            this.items = items;
            this.from = from;
            this.to = to;
        }

        @Override
        public Iterator<Object> iterator() {
            Object[] items = this.items;
            int end = this.to;
            return new Iterator<>() {
                private int at = Slice.this.from;

                @Override
                public boolean hasNext() {
                    return this.at < end;
                }

                @Override
                public Object next() {
                    if (this.at >= end) throw new NoSuchElementException();
                    return items[this.at++];
                }
            };
        }

        @Override
        public int size() {
            return this.to - this.from;
        }

        @Override
        public void clear() {
            this.items = NONE;
            this.from = this.to = 0;
        }

        @Override
        public boolean offer(Object o) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Object poll() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Object peek() {
            return this.from < this.to ? this.items[this.from] : null;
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

    public static final class Worker extends ForkJoinWorkerThread {
        public int irisParticleId;

        Worker(ForkJoinPool pool) {
            super(null, pool, true);
            setName("Polydium Particle Extract " + getPoolIndex());
        }
    }

    /**
     * Appends every particle of {@code from} to {@code into}, layer by layer. Only each layer's first particle goes through
     * {@code add}; the rest are copied in bulk, so a mod hooking {@code QuadParticleRenderState.add} sees one call per
     * layer and slice.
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
            while (total > dst.polydium$capacity())
                dst.polydium$grow();
            System.arraycopy(f, 12, dst.polydium$floatValues(), at * 12, (n - 1) * 12);
            System.arraycopy(i, 2, dst.polydium$intValues(), at * 2, (n - 1) * 2);
            IrisParticleIds.copy(src, dst, at - 1, n);
            dst.polydium$setParticleCount(total);
            added += n - 1;
        }
        QuadParticleRenderStateAccessor count = (QuadParticleRenderStateAccessor) into;
        count.polydium$setParticleCount(count.polydium$particleCount() + added);
    }
}
//?}
