package org.polyfrost.polydium.client.perf;

//? if < 1.21.11 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.ref.WeakReference;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BiomeColorMemo {
    public static final BiomeColorMemo SKY = new BiomeColorMemo();
    public static final BiomeColorMemo FOG = new BiomeColorMemo();

    private WeakReference<Level> level = new WeakReference<>(null);
    private double x;
    private double y;
    private double z;
    private long gameTime;
    private long dayTime;
    private Vec3 result;

    private BiomeColorMemo() {
    }

    public Vec3 get(Level level, Vec3 pos) {
        Vec3 result = this.result;
        if (result == null || !RenderSystem.isOnRenderThread() || pos.x != this.x || pos.y != this.y || pos.z != this.z
                || level.getGameTime() != this.gameTime || level.getDayTime() != this.dayTime || !this.level.refersTo(level)) {
            return null;
        }
        return result;
    }

    public Vec3 put(Level level, Vec3 pos, Vec3 result) {
        if (RenderSystem.isOnRenderThread()) {
            if (!this.level.refersTo(level)) {
                this.level = new WeakReference<>(level);
            }
            this.x = pos.x;
            this.y = pos.y;
            this.z = pos.z;
            this.gameTime = level.getGameTime();
            this.dayTime = level.getDayTime();
            this.result = result;
        }
        return result;
    }
}
*///?}
