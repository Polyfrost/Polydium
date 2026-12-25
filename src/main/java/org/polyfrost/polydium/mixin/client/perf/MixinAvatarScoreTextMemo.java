package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.10 && < 26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import org.polyfrost.polydium.client.perf.NameTagMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AvatarRenderer.class)
public abstract class MixinAvatarScoreTextMemo {
    @ModifyExpressionValue(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/entity/ClientAvatarEntity;belowNameDisplay()Lnet/minecraft/network/chat/Component;"))
    private @Nullable Component polydium$reuseScoreText(Component scoreText, Avatar avatar) {
        return ((NameTagMemo) avatar).polydium$reuseScoreText(scoreText);
    }
}
*///?}
