package org.polyfrost.polydium.client.perf;

import com.google.common.collect.MapMaker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.Map;

/** One pet raycast. The hit is weak because it reaches the level, which would keep the weak player keys alive. */
public record NotEnoughAnimationsPetHit(long tick, Vec3 from, Vec3 to, AABB box, WeakReference<EntityHitResult> hit) {
    public static final Map<Object, NotEnoughAnimationsPetHit> BY_PLAYER = new MapMaker().weakKeys().makeMap();

    public static NotEnoughAnimationsPetHit of(long tick, Vec3 from, Vec3 to, AABB box, EntityHitResult hit) {
        return new NotEnoughAnimationsPetHit(tick, from, to, box, hit == null ? null : new WeakReference<>(hit));
    }

    public boolean answers(long tick, Vec3 from, Vec3 to, AABB box) {
        return this.tick == tick && this.from.equals(from) && this.to.equals(to) && this.box.equals(box);
    }
}
