package org.polyfrost.polydium.mixin.client.compat.voicechat;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import org.polyfrost.polydium.compat.VoicechatSetupPrompt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.gui.onboarding.OnboardingManager", remap = false)
public abstract class MixinVoicechatSetupPrompt {
    @WrapWithCondition(method = "onConnecting()V", at = @At(value = "INVOKE", target = "Lde/maxhenkel/voicechat/voice/client/ChatUtils;sendModMessage"), remap = false, require = 0)
    private static boolean polydium$promptOnce(Component message) {
        return VoicechatSetupPrompt.claim(FabricLoader.getInstance().getGameDir().resolve("polydium").resolve("voicechat-setup-prompted"));
    }
}
