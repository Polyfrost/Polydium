package org.polyfrost.polydium.compat;

public interface BobbyMergeTarget {
    int NONE = -1;

    int polydium$getMergeTarget();

    void polydium$setMergeTarget(int target);
}
