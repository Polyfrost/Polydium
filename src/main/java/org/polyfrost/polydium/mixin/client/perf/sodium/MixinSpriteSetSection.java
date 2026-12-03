package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if < 26.1 {
/*import net.caffeinemc.mods.sodium.client.render.chunk.region.RenderRegion;
import org.polyfrost.polydium.client.perf.SpriteSet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//? if >= 1.21.1 {
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else
/^import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;^/

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSection", remap = false)
public abstract class MixinSpriteSetSection {
    @Shadow @Final private RenderRegion region;

    @Inject(method = {"setRenderState", "clearRenderState"}, at = @At("TAIL"), require = 0)
    //? if >= 1.21.1 {
    private void polydium$forgetRegionSprites(CallbackInfoReturnable<Boolean> cir) {
    //?} else
    /^private void polydium$forgetRegionSprites(CallbackInfo ci) {^/
        if ((Object) this.region instanceof SpriteSet.Access access) {
            access.polydium$forgetSprites();
        }
    }
}
*///?}
