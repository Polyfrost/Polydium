package org.polyfrost.polydium.mixin.client.compat.krypton;

//? if < 26.4 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import javax.crypto.SecretKey;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Connection.class, priority = 1500)
public abstract class MixinKryptonNullSessionKey {
    //? if >= 26.1 {
    @TargetHandler(mixin = "me.steinborn.krypton.mixin.shared.network.pipeline.encryption.ConnectionMixin", name = "setupEncryption")
    //?} else
    /^@TargetHandler(mixin = "me.steinborn.krypton.mixin.shared.network.pipeline.encryption.ClientConnectionMixin", name = "setupEncryption")^/
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true)
    private void polydium$skipNullKey(SecretKey key, CallbackInfo ci) {
        if (key == null) {
            ci.cancel();
        }
    }
}
*///?}
