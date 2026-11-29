package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 {
import net.minecraft.client.gui.navigation.ScreenRectangle;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.ScreenArea;
//?} else {
/*import net.minecraft.client.gui.render.state.ScreenArea;
*///?}

import java.util.Arrays;
import java.util.List;

public final class GuiAreaIndex {
    public static final int MIN_SIZE = 16;
    private static final int BAND_SHIFT = 4;
    private static final int MAX_BANDS = 8;
    private static final int MIN_BAND = -256;
    private static final int MAX_BAND = 1024;

    private int[] left = new int[32];
    private int[] top = new int[32];
    private int[] right = new int[32];
    private int[] bottom = new int[32];
    private int count;

    private int[] tall = new int[8];
    private int tallCount;

    private int bandBase;
    private int[][] bands = new int[0][];
    private int[] bandCounts = new int[0];

    private int indexed;
    private Object lastIndexed;

    public boolean intersects(List<? extends ScreenArea> areas, ScreenRectangle query) {
        sync(areas);
        int ql = query.left();
        int qt = query.top();
        int qr = query.right();
        int qb = query.bottom();
        for (int i = 0; i < tallCount; i++) {
            if (hits(tall[i], ql, qt, qr, qb)) {
                return true;
            }
        }
        int first = Math.min(qt, qb) >> BAND_SHIFT;
        int last = Math.max(qt, qb) >> BAND_SHIFT;
        if (last - first >= MAX_BANDS) {
            for (int i = 0; i < count; i++) {
                if (hits(i, ql, qt, qr, qb)) {
                    return true;
                }
            }
            return false;
        }
        int from = Math.max(first - bandBase, 0);
        int to = Math.min(last - bandBase, bands.length - 1);
        for (int band = from; band <= to; band++) {
            int[] members = bands[band];
            for (int i = 0, n = bandCounts[band]; i < n; i++) {
                if (hits(members[i], ql, qt, qr, qb)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hits(int i, int ql, int qt, int qr, int qb) {
        return left[i] < qr && right[i] > ql && top[i] < qb && bottom[i] > qt;
    }

    private void sync(List<? extends ScreenArea> areas) {
        int size = areas.size();
        if (indexed > size || (indexed > 0 && areas.get(indexed - 1) != lastIndexed)) {
            clear();
        }
        for (int i = indexed; i < size; i++) {
            add(areas.get(i).bounds());
        }
        indexed = size;
        lastIndexed = size > 0 ? areas.get(size - 1) : null;
    }

    public void clear() {
        count = 0;
        tallCount = 0;
        Arrays.fill(bandCounts, 0);
        indexed = 0;
        lastIndexed = null;
    }

    private void add(ScreenRectangle bounds) {
        if (bounds == null) {
            return;
        }
        if (count == left.length) {
            int capacity = count * 2;
            left = Arrays.copyOf(left, capacity);
            top = Arrays.copyOf(top, capacity);
            right = Arrays.copyOf(right, capacity);
            bottom = Arrays.copyOf(bottom, capacity);
        }
        int index = count++;
        left[index] = bounds.left();
        top[index] = bounds.top();
        right[index] = bounds.right();
        bottom[index] = bounds.bottom();
        int first = Math.min(top[index], bottom[index]) >> BAND_SHIFT;
        int last = Math.max(top[index], bottom[index]) >> BAND_SHIFT;
        if (last - first >= MAX_BANDS || first < MIN_BAND || last > MAX_BAND) {
            if (tallCount == tall.length) {
                tall = Arrays.copyOf(tall, tallCount * 2);
            }
            tall[tallCount++] = index;
            return;
        }
        ensureBands(first, last);
        for (int band = first - bandBase, end = last - bandBase; band <= end; band++) {
            int[] members = bands[band];
            int n = bandCounts[band];
            if (members == null) {
                members = bands[band] = new int[8];
            } else if (n == members.length) {
                members = bands[band] = Arrays.copyOf(members, n * 2);
            }
            members[n] = index;
            bandCounts[band] = n + 1;
        }
    }

    private void ensureBands(int first, int last) {
        if (bands.length == 0) {
            bandBase = first;
            bands = new int[last - first + 1][];
            bandCounts = new int[bands.length];
            return;
        }
        int base = Math.min(bandBase, first);
        int end = Math.max(bandBase + bands.length - 1, last);
        if (base == bandBase && end == bandBase + bands.length - 1) {
            return;
        }
        int[][] grown = new int[end - base + 1][];
        int[] grownCounts = new int[grown.length];
        System.arraycopy(bands, 0, grown, bandBase - base, bands.length);
        System.arraycopy(bandCounts, 0, grownCounts, bandBase - base, bandCounts.length);
        bands = grown;
        bandCounts = grownCounts;
        bandBase = base;
    }
}
//?}
