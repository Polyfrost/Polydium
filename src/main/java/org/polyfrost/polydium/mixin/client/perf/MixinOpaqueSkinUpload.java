package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 && < 26.4 {
/*import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.OpaqueSkinTexture;
import org.polyfrost.polydium.client.perf.OpaqueSkins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DynamicTexture.class)
public abstract class MixinOpaqueSkinUpload implements OpaqueSkinTexture {
    @Unique
    private Identifier polydium$opaqueSkin;

    @Override
    public void polydium$setOpaqueSkin(Identifier id) {
        this.polydium$opaqueSkin = id;
    }

    // A second upload means a mod changed the pixels.
    @Inject(method = "upload", at = @At("HEAD"))
    private void polydium$forgetChangedSkin(CallbackInfo ci) {
        if (this.polydium$opaqueSkin != null) {
            OpaqueSkins.forget(this.polydium$opaqueSkin);
            this.polydium$opaqueSkin = null;
        }
    }
}
*///?}
