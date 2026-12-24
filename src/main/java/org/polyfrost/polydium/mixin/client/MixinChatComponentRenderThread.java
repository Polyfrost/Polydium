package org.polyfrost.polydium.mixin.client;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
//? if >= 26.1 {
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
//?} else
/*import net.minecraft.client.GuiMessageTag;*/
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(ChatComponent.class)
public abstract class MixinChatComponentRenderThread {
    @Shadow
    @Final
    private Minecraft minecraft;

    //? if >= 26.1 {
    @WrapMethod(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V")
    private void polydium$addOnRenderThread(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, Operation<Void> original) {
        if (this.minecraft.isSameThread())
            original.call(message, signature, source, tag);
        else
            this.minecraft.execute(() -> original.call(message, signature, source, tag));
    }
    //?} else {
    /*@WrapMethod(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V")
    private void polydium$addOnRenderThread(Component message, MessageSignature signature, GuiMessageTag tag, Operation<Void> original) {
        if (this.minecraft.isSameThread())
            original.call(message, signature, tag);
        else
            this.minecraft.execute(() -> original.call(message, signature, tag));
    }
    *///?}
}
//?}
