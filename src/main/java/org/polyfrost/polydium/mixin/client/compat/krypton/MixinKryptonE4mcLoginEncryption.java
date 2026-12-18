package org.polyfrost.polydium.mixin.client.compat.krypton;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import net.minecraft.network.Connection;
import net.minecraft.server.network.ServerLoginPacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Krypton and e4mc both {@code @Redirect} the {@code Crypt.getCipher} call in {@code handleKey}, which makes Krypton's
 * mixin fail and kills every integrated server login. Krypton's mixin is cancelled while e4mc is loaded, and this
 * hands the session key to Krypton's native cipher pipeline at {@code setEncryptionKey} instead. e4mc returns null
 * ciphers for its own tunnel connections, which keep the original call so e4mc can skip encryption.
 */
@Mixin(ServerLoginPacketListenerImpl.class)
public abstract class MixinKryptonE4mcLoginEncryption {
    @WrapOperation(method = "handleKey", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;setEncryptionKey(Ljavax/crypto/Cipher;Ljavax/crypto/Cipher;)V"))
    private void polydium$kryptonEncryption(Connection connection, Cipher decrypt, Cipher encrypt, Operation<Void> original, @Local SecretKey secretKey) throws Throwable {
        if (decrypt == null || encrypt == null) {
            original.call(connection, decrypt, encrypt);
            return;
        }
        KryptonEncryption.SETUP.invoke(connection, secretKey);
    }

    private static final class KryptonEncryption {
        static final MethodHandle SETUP;

        static {
            try {
                Class<?> extension = Class.forName("me.steinborn.krypton.mod.shared.network.ClientConnectionEncryptionExtension", false, Connection.class.getClassLoader());
                SETUP = MethodHandles.publicLookup()
                    .findVirtual(extension, "setupEncryption", MethodType.methodType(void.class, SecretKey.class))
                    .asType(MethodType.methodType(void.class, Connection.class, SecretKey.class));
            } catch (ReflectiveOperationException e) {
                throw new ExceptionInInitializerError(e);
            }
        }
    }
}
