/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/util/SegmentedManager.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.util;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongBidirectionalIterator;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongRBTreeSet;

import java.util.Random;

public class SegmentedManager {
    public static final long SIZE_LIMIT = -1;

    private final int ADDR_BITS = 34;
    private final int SIZE_BITS = 64 - ADDR_BITS;
    private final long SIZE_MSK = (1L<<SIZE_BITS)-1;
    private final long ADDR_MSK = (1L<<ADDR_BITS)-1;
    private final LongRBTreeSet FREE = new LongRBTreeSet();
    private final LongRBTreeSet TAKEN = new LongRBTreeSet();

    private long sizeLimit = Long.MAX_VALUE;
    private long totalSize;
    public boolean resized;

    public long getSize() {
        return totalSize;
    }

    public long alloc(int size) {
        if (size == 0) throw new IllegalArgumentException();
        var iter = FREE.iterator(((long) size << ADDR_BITS)-1);
        if (!iter.hasNext()) {
            resized = true;
            long addr = totalSize;
            if (totalSize+size>sizeLimit) {
                return SIZE_LIMIT;
            }
            totalSize += size;
            TAKEN.add((addr<<SIZE_BITS)|((long) size));
            return addr;
        } else {
            long slot = iter.nextLong();
            iter.remove();
            if ((slot >>> ADDR_BITS) == size) {
                TAKEN.add((slot<<SIZE_BITS)|(slot >>> ADDR_BITS));
            } else {
                TAKEN.add(((slot&ADDR_MSK)<<SIZE_BITS)|size);
                FREE.add((((slot >>> ADDR_BITS)-size)<<ADDR_BITS)|((slot&ADDR_MSK)+size));
            }
            resized = false;
            return slot&ADDR_MSK;
        }
    }

    public int free(long addr) {
        addr &= ADDR_MSK;
        var iter = TAKEN.iterator(addr<<SIZE_BITS);
        long slot = iter.nextLong();
        if (slot>>SIZE_BITS != addr) {
            throw new IllegalStateException();
        }
        long size = slot&SIZE_MSK;
        iter.remove();

        if (iter.hasPrevious()) {
            long prevSlot = iter.previousLong();
            long endAddr = (prevSlot>>>SIZE_BITS) + (prevSlot&SIZE_MSK);
            if (endAddr != addr) {
                long delta = (addr - endAddr);
                FREE.remove((delta<<ADDR_BITS)|endAddr);
                slot = (endAddr<<SIZE_BITS) | ((slot&SIZE_MSK) + delta);
            }
            iter.nextLong();
        }
        else if (!FREE.isEmpty()) {
            if (FREE.remove(addr<<ADDR_BITS)) {
                slot = addr + size;
            }
        }

        if (iter.hasNext()) {
            long nextSlot = iter.nextLong();
            long endAddr = (slot>>>SIZE_BITS) + (slot&SIZE_MSK);
            if (endAddr != nextSlot>>>SIZE_BITS) {
                long delta = ((nextSlot>>>SIZE_BITS) - endAddr);
                FREE.remove((delta<<ADDR_BITS)|endAddr);
                slot = (slot&(ADDR_MSK<<SIZE_BITS)) | ((slot&SIZE_MSK) + delta);
            }
        }
        else {
            resized = true;
            totalSize -= (slot&SIZE_MSK);
            return (int) size;
        }

        resized = false;
        slot = (slot>>>SIZE_BITS) | (slot<<ADDR_BITS);
        FREE.add(slot);
        return (int) size;
    }

    public boolean expand(long addr, int extra) {
        addr &= ADDR_MSK;
        var iter = TAKEN.iterator(addr<<SIZE_BITS);
        if (!iter.hasNext()) {
            return false;
        }
        long slot = iter.nextLong();
        if (slot>>SIZE_BITS != addr) {
            throw new IllegalStateException();
        }
        long updatedSlot = (slot & (ADDR_MSK << SIZE_BITS)) | ((slot & SIZE_MSK) + extra);
        resized = false;
        if (iter.hasNext()) {
            long next = iter.nextLong();
            long endAddr = (slot>>>SIZE_BITS)+(slot&SIZE_MSK);
            long delta = (next>>>SIZE_BITS) - endAddr;
            if (extra <= delta) {
                FREE.remove((delta<<ADDR_BITS)|endAddr);
                iter.previousLong();
                iter.previousLong();
                iter.remove();
                TAKEN.add(updatedSlot);
                if (extra != delta) {
                    FREE.add(((delta-extra)<<ADDR_BITS)|(endAddr+extra));
                }
                return true;
            } else {
                return false;
            }
        } else {
            if (totalSize+extra>sizeLimit)
                return false;
            iter.remove();
            TAKEN.add(updatedSlot);
            totalSize += extra;
            resized = true;
            return true;
        }
    }

    public long getSize(long addr) {
        addr &= ADDR_MSK;
        var iter = TAKEN.iterator(addr << SIZE_BITS);
        if (!iter.hasNext())
            throw new IllegalArgumentException();
        long slot = iter.nextLong();
        if (slot>>SIZE_BITS != addr) {
            throw new IllegalStateException();
        }
        return slot&SIZE_MSK;
    }

    public static void main(String[] args) {

        for (int j = 0; j < 10000; j++) {
            Random r = new Random(j);
            SegmentedManager m = new SegmentedManager();
            LongList l = new LongArrayList();
            for (int i = 0; i < 5000; i++) {
                int ac = r.nextInt(3);
                if ( ac ==0 || l.isEmpty()) {
                    long a = m.alloc(r.nextInt(1000) + 1);
                    l.add(a);
                } else if (ac == 1) {
                    m.free(l.removeLong(r.nextInt(l.size())));
                } else {
                    m.expand(l.getLong(r.nextInt(l.size())), r.nextInt(10) + 1);
                }
            }

            for (long a : l) {
                m.free(a);
            }
            if (m.getSize() != 0) {
                System.out.println(j);
                return;
            }
        }
    }

    public void setLimit(long size) {
        this.sizeLimit = size;
    }
}
