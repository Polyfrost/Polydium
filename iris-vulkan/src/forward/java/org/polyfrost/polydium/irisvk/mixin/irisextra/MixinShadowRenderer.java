package org.polyfrost.polydium.irisvk.mixin.irisextra;

import fr.madu59.irisextra.client.config.SettingsManager;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import org.objectweb.asm.Opcodes;
import org.joml.Vector3d;
import org.polyfrost.polydium.iris.mixinterface.ShadowRenderRegion;
import org.polyfrost.polydium.iris.shadows.ShadowRenderTargets;
import org.polyfrost.polydium.iris.shadows.ShadowRenderer;
import org.polyfrost.polydium.iris.uniforms.CameraUniforms;
import org.polyfrost.polydium.irisvk.irisextra.ShadowCache;
import org.polyfrost.polydium.irisvk.irisextra.ShadowFaceCulling;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ShadowRenderer.class, remap = false)
public abstract class MixinShadowRenderer implements ShadowCache {
    @Shadow
    @Final
    private float intervalSize;

    @Shadow
    @Final
    private ShadowRenderTargets targets;

    @Unique
    private int polydium$cachedFrames = Integer.MAX_VALUE;

    @Unique
    private float polydium$angle;

    @Unique
    private final Vector3d polydium$origin = new Vector3d();

    @Unique
    private boolean polydium$cached;

    @Shadow
    private static float getShadowAngle() {
        throw new AssertionError();
    }

    @Override
    public boolean polydium$beginFrame() {
        int cachingFrames = SettingsManager.SHADOW_CACHING_FRAMES.getValue();
        if (cachingFrames <= 0 || this.intervalSize == 0.0f || this.targets.isFullClearRequired()) {
            this.polydium$cachedFrames = Integer.MAX_VALUE;
            this.polydium$cached = false;
            return true;
        }

        Vector3d camera = CameraUniforms.getUnshiftedCameraPosition();
        double x = camera.x - camera.x % this.intervalSize;
        double y = camera.y - camera.y % this.intervalSize;
        double z = camera.z - camera.z % this.intervalSize;
        float angle = getShadowAngle();
        this.polydium$cached = this.polydium$cachedFrames < cachingFrames
                && this.polydium$origin.equals(x, y, z) && Math.abs(angle - this.polydium$angle) <= 0.001f;

        if (this.polydium$cached) {
            this.polydium$cachedFrames++;
        } else {
            this.polydium$cachedFrames = 0;
            this.polydium$angle = angle;
            this.polydium$origin.set(x, y, z);
        }
        return !this.polydium$cached;
    }

    @Inject(method = "renderShadows", at = @At("HEAD"), cancellable = true)
    private void polydium$skipCachedShadows(CallbackInfo ci) {
        if (this.polydium$cached) ci.cancel();
    }

    @Inject(method = "renderShadowPass", at = @At(value = "FIELD", opcode = Opcodes.PUTSTATIC, shift = At.Shift.AFTER,
            target = "Lorg/polyfrost/polydium/iris/shadows/ShadowRenderer;MODELVIEW:Lorg/joml/Matrix4f;"))
    private void polydium$faceLight(CallbackInfo ci) {
        if (!ShadowFaceCulling.beginShadowPass()) return;
        SodiumWorldRenderer renderer = SodiumWorldRenderer.instanceNullable();
        RenderSectionManager sections = renderer == null ? null : ((SodiumWorldRendererAccessor) renderer).getRenderSectionManager();
        if (sections == null) return;
        for (RenderRegion region : ((RenderSectionManagerAccessor) sections).getRegions().getLoadedRegions()) {
            ((ShadowRenderRegion) region).iris$forceClearAllBatches();
        }
    }
}
