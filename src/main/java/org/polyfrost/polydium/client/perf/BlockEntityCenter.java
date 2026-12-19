package org.polyfrost.polydium.client.perf;

import net.minecraft.world.phys.Vec3;

public interface BlockEntityCenter {
    default Vec3 polydium$center() {
        throw new UnsupportedOperationException();
    }

    default void polydium$setCenter(Vec3 center) {
        throw new UnsupportedOperationException();
    }
}
