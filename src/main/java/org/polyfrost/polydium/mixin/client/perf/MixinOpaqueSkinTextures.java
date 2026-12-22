package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.texture.TextureManager;
//? if < 26.4 {
/*import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.polyfrost.polydium.client.perf.OpaqueSkinTexture;
*///?}
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.client.perf.OpaqueSkins;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureManager.class)
public abstract class MixinOpaqueSkinTextures {
    @Inject(method = {/*? if >= 26.4 {*/"registerProvider"/*?} else {*//*"register"*//*?}*/, "release"}, at = @At("HEAD"))
    private void polydium$forgetSkin(CallbackInfo ci, @Local(argsOnly = true) Identifier id) {
        OpaqueSkins.forget(id);
    }

    //? if < 26.4 {
    /*@Inject(method = "register", at = @At("TAIL"))
    private void polydium$markSkin(Identifier id, AbstractTexture texture, CallbackInfo ci) {
        if (OpaqueSkins.isSkin(id) && texture instanceof DynamicTexture skin && skin.getPixels() != null && OpaqueSkins.mark(id, skin.getPixels()))
            ((OpaqueSkinTexture) skin).polydium$setOpaqueSkin(id);
    }
    *///?}
}
//?}
