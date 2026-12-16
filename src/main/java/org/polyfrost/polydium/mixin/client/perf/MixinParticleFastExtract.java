package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.10 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState;
*///?}
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.ParticleFastExtract;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Extracts a quad particle in one method: the camera's rotation is used as it is instead of copied into a new
 * quaternion, and the values go straight to the render state, the same ones vanilla's extract, extractRotatedQuad and
 * the hooks in them produce. See {@link ParticleFastExtract} for which hooks are reproduced and when it steps aside.
 */
@Mixin(SingleQuadParticle.class)
public abstract class MixinParticleFastExtract extends Particle {
    @Shadow
    protected float rCol;
    @Shadow
    protected float gCol;
    @Shadow
    protected float bCol;
    @Shadow
    protected float alpha;
    @Shadow
    protected float roll;
    @Shadow
    protected float oRoll;
    @Shadow
    protected TextureAtlasSprite sprite;

    protected MixinParticleFastExtract(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Shadow
    public abstract SingleQuadParticle.FacingCameraMode getFacingCameraMode();

    @Shadow
    public abstract float getQuadSize(float partialTick);

    @Shadow
    protected abstract float getU0();

    @Shadow
    protected abstract float getU1();

    @Shadow
    protected abstract float getV0();

    @Shadow
    protected abstract float getV1();

    @Shadow
    protected abstract SingleQuadParticle.Layer getLayer();

    @WrapMethod(method = "extract")
    private void polydium$fastExtract(QuadParticleRenderState state, Camera camera, float partialTick, Operation<Void> original) {
        if (!PolydiumToggles.particleFastExtract || !this.polydium$extractFast(state, camera, partialTick)) {
            original.call(state, camera, partialTick);
        }
    }

    @Unique
    private boolean polydium$extractFast(QuadParticleRenderState state, Camera camera, float partialTick) {
        SingleQuadParticle self = (SingleQuadParticle) (Object) this;
        if (!ParticleFastExtract.ready() || !ParticleFastExtract.eligible(self.getClass())) {
            return false;
        }
        try {
            float scale = ParticleFastExtract.overflowScale(self);
            if (Float.isNaN(scale)) {
                return false;
            }
            // extract
            ParticleFastExtract.smoothSprite(self);
            SingleQuadParticle.FacingCameraMode mode = this.getFacingCameraMode();
            Quaternionf rotation;
            if (mode == SingleQuadParticle.FacingCameraMode.LOOKAT_XYZ && this.roll == 0.0F) {
                rotation = camera.rotation(); // what vanilla copies into its new quaternion; only read here
            } else {
                rotation = new Quaternionf();
                mode.setRotation(rotation, camera, partialTick);
                if (this.roll != 0.0F) {
                    rotation.rotateZ(Mth.lerp(partialTick, this.oRoll, this.roll));
                }
            }
            // extractRotatedQuad(state, camera, rotation, partialTick)
            Vec3 pos = camera.position();
            float x = (float) (Mth.lerp((double) partialTick, this.xo, this.x) - pos.x());
            float y = (float) (Mth.lerp((double) partialTick, this.yo, this.y) - pos.y());
            float z = (float) (Mth.lerp((double) partialTick, this.zo, this.z) - pos.z());
            // extractRotatedQuad(state, rotation, x, y, z, partialTick), arguments in vanilla's order
            ParticleFastExtract.tickSprite(self, this.sprite);
            state.add(
                    this.getLayer(),
                    x,
                    y,
                    z,
                    rotation.x,
                    rotation.y,
                    rotation.z,
                    rotation.w,
                    this.getQuadSize(partialTick) * scale,
                    this.getU0(),
                    this.getU1(),
                    this.getV0(),
                    this.getV1(),
                    ARGB.colorFromFloat(this.alpha, this.rCol, this.gCol, this.bCol),
                    ParticleFastExtract.staticLight() ? ParticleFastExtract.STATIC_LIGHT : /*? if >= 26.1 {*/this.getLightCoords(partialTick)/*?} else {*//*this.getLightColor(partialTick)*//*?}*/
            );
            return true;
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
    }
}
//?}
