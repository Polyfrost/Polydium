package org.polyfrost.polydium.client.perf;

import net.minecraft.world.phys.Vec3;

public interface BlockEntityCenter {
    Vec3 polydium$center();

    void polydium$setCenter(Vec3 center);
}
