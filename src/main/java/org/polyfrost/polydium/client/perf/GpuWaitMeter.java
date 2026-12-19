package org.polyfrost.polydium.client.perf;

public final class GpuWaitMeter {

    private static final long WINDOW = 500_000_000L;
    private static final double DECAY = 0.95;
    private static final double MIN_WAIT = 0.02;
    private static final double NO_GAIN = 2.0;
    private static final int PROBE_AT = 60;
    private static final double NOISE = 0.03;
    private static final int MAX_FAILURES = 5;

    private static long windowStart = System.nanoTime();
    private static long waited;
    private static long waitStart;
    private static long culled;
    private static int frames;
    private static int cullWindows;
    private static int failures;
    private static int warm;
    private static boolean cullingRan;
    private static boolean cullingTested;
    private static boolean cullingHid;
    private static boolean cullingPays;
    private static double share;
    private static double waitWithoutCulling;
    private static double cullShare;
    private static double teardown;
    private static double waitPerFrameOff;
    private static double frameTimeOff;

    private GpuWaitMeter() {
    }

    public static void beginWait() {
        waitStart = System.nanoTime();
    }

    public static void endWait() {
        endWait(System.nanoTime());
    }

    static void endWait(long now) {
        waited += now - waitStart;

        if (now - windowStart < WINDOW)
            return;

        long span = now - windowStart;

        share = (double) waited / span;

        boolean trial = false;
        boolean settled = true;

        if (cullingRan) {
            if (warm > 0) {
                cullShare = (double) culled / span;
                teardown = 0.0;
            }

            waitWithoutCulling = Math.max(share, waitWithoutCulling * DECAY);

            boolean measured = cullingTested && warm == 2 && frameTimeOff > 0.0 && frames > 0;
            double margin = frameTimeOff * NOISE;
            double frameTime = (double) span / frames;
            boolean gains = measured && (frameTime < frameTimeOff - margin
                    || (frameTime <= frameTimeOff + margin && (double) (waited + culled) / frames < waitPerFrameOff - margin));

            if (measured)
                frameTimeOff = 0.0;

            if (cullingTested && (!cullingHid || (measured && !gains))) {
                penalize();
            } else {
                trial = warm < 2;

                if (gains)
                    failures = 0;
            }

            warm = cullingTested ? warm + 1 : 0;
            cullWindows++;
        } else {
            settled = cullWindows == 0;
            waitWithoutCulling = share;

            if (settled) {
                waitPerFrameOff = frames > 0 ? (double) waited / frames : 0.0;
                frameTimeOff = frames > 0 ? (double) span / frames : 0.0;
            }

            cullShare *= DECAY;
            teardown = Math.max(teardown * DECAY, (double) culled / span);

            cullWindows = 0;
            warm = 0;
        }

        cullingPays = (trial || waitWithoutCulling > Math.max(cullShare + teardown, MIN_WAIT)) && cullWindows < PROBE_AT && settled;
        windowStart = now;
        waited = 0L;
        culled = 0L;
        frames = 0;
        cullingRan = false;
        cullingTested = false;
        cullingHid = false;
    }

    private static void penalize() {
        cullShare = Math.max(cullShare, waitWithoutCulling * Math.scalb(NO_GAIN, failures));
        failures = Math.min(failures + 1, MAX_FAILURES);
    }

    public static void addCullFrame(long nanos, boolean tested, boolean hiding) {
        culled += nanos;
        cullingRan = true;
        cullingTested |= tested;
        cullingHid |= hiding;
    }

    public static void frame() {
        frames++;
    }

    public static void addCullCost(long nanos) {
        culled += nanos;
    }

    public static boolean cullingPays() {
        return cullingPays;
    }

    public static double waitShare() {
        return share;
    }
}
