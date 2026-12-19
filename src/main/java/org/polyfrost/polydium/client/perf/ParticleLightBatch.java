package org.polyfrost.polydium.client.perf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import org.polyfrost.polydium.mixin.client.perf.lambdynlights.ParticleLevelAccessor;
import org.polyfrost.polydium.mixin.client.perf.lambdynlights.ParticleLightSourceInvoker;

import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ParticleLightBatch {
    private static final int SLOTS = 128;

    @SuppressWarnings({"unchecked", "rawtypes"}) // generic array creation needs the raw type
    private static final ArrayList<Particle>[] slots = new ArrayList[SLOTS];

    static {
        for (int i = 0; i < SLOTS; i++)
            slots[i] = new ArrayList<>();
    }

    private static final ConcurrentLinkedQueue<Particle> overflow = new ConcurrentLinkedQueue<>();
    private static final AtomicBoolean overflowScheduled = new AtomicBoolean();

    private static volatile boolean pending;

    private ParticleLightBatch() {
    }

    public static boolean defer(Particle particle) {
        if (Thread.currentThread() instanceof ForkJoinWorkerThread worker && worker.getPoolIndex() < SLOTS && isTickPool(worker.getPool())) {
            slots[worker.getPoolIndex()].add(particle);
            pending = true;
            return true;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.isSameThread())
            return false;

        overflow.add(particle);
        pending = true;
        if (!overflowScheduled.getAndSet(true))
            mc.execute(ParticleLightBatch::drainOverflow);
        return true;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    private static boolean isTickPool(ForkJoinPool pool) {
        //? if >= 1.21.10 {
        return ParticleTickOverlap.isTickPool(pool);
        //?} else {
        /*return pool == ForkJoinPool.commonPool();
        *///?}
    }

    public static boolean ticksSettled() {
        //? if >= 1.21.10 {
        return !ParticleTickOverlap.pending();
        //?} else {
        /*return true;
        *///?}
    }

    public static void drain() {
        if (!pending)
            return;

        pending = false;
        ClientLevel level = Minecraft.getInstance().level;

        for (ArrayList<Particle> slot : slots) {
            int size = slot.size();

            if (size == 0)
                continue;

            for (int i = 0; i < size; i++)
                tick(slot.get(i), level);

            slot.clear();
        }

        drainOverflow();
    }

    public static void drainOverflow() {
        overflowScheduled.set(false);
        ClientLevel level = Minecraft.getInstance().level;
        Particle particle;
        while ((particle = overflow.poll()) != null)
            tick(particle, level);
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    private static void tick(Particle particle, ClientLevel level) {
        if (((ParticleLevelAccessor) particle).polydium$level() == level)
            ParticleLightSourceInvoker.polydium$doTickParticle(particle);
    }
}
