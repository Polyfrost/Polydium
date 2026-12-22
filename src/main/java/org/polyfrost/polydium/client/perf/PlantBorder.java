package org.polyfrost.polydium.client.perf;

/** Which sections of one render region are too far away for plants. Positions are in sections from the region's origin. */
public final class PlantBorder {
    private static final int DISTANCE_SQUARED = 16 * 16;
    /** The border follows the camera only after it moved further than this, so flying along a section edge changes nothing. */
    private static final int SLACK = 1;
    private static final int LAST_X = 7;
    private static final int LAST_Y = 3;
    private static final int LAST_Z = 7;

    private static final int UNKNOWN = 0;
    private static final int NEAR = 1;
    private static final int MIXED = 2;
    private static final int FAR = 3;

    private int x;
    private int y;
    private int z;
    private int side = UNKNOWN;

    /** @return whether the set of far sections may have changed */
    public boolean move(int cameraX, int cameraY, int cameraZ) {
        if (this.side != UNKNOWN && Math.abs(cameraX - this.x) <= SLACK && Math.abs(cameraY - this.y) <= SLACK && Math.abs(cameraZ - this.z) <= SLACK)
            return false;

        int previous = this.side;

        this.x = cameraX;
        this.y = cameraY;
        this.z = cameraZ;

        if (square(nearest(cameraX, LAST_X)) + square(nearest(cameraY, LAST_Y)) + square(nearest(cameraZ, LAST_Z)) > DISTANCE_SQUARED)
            this.side = FAR;
        else if (square(furthest(cameraX, LAST_X)) + square(furthest(cameraY, LAST_Y)) + square(furthest(cameraZ, LAST_Z)) <= DISTANCE_SQUARED)
            this.side = NEAR;
        else
            this.side = MIXED;

        return this.side == MIXED || this.side != previous;
    }

    /** @return whether some sections may have been far */
    public boolean forget() {
        boolean hid = this.side > NEAR;
        this.side = UNKNOWN;
        return hid;
    }

    public boolean isFar(int sectionX, int sectionY, int sectionZ) {
        return this.side == FAR
                || this.side == MIXED && square(sectionX - this.x) + square(sectionY - this.y) + square(sectionZ - this.z) > DISTANCE_SQUARED;
    }

    private static int nearest(int camera, int last) {
        return Math.max(Math.max(-camera, camera - last), 0);
    }

    private static int furthest(int camera, int last) {
        return Math.max(Math.abs(camera), Math.abs(camera - last));
    }

    private static long square(int distance) {
        return (long) distance * distance;
    }
}
