package org.polyfrost.polydium.mixin.client.compat.flashback;

//? if >= 1.21.11 {
import java.util.HashMap;
import net.minecraft.network.protocol.common.ClientboundUpdateTagsPacket;
import org.polyfrost.polydium.compat.FlashbackTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Pseudo
@Mixin(targets = {
        "com.moulberry.flashback.playback.ReplayConfigurationPacketHandler",
        "com.moulberry.flashback.playback.ReplayGamePacketHandler"
}, remap = false)
public abstract class MixinReplayMissingTags {
    // method_11126 is the intermediary name, which Flashback's 1.21.11 jar uses
    @ModifyVariable(method = {"handleUpdateTags", "method_11126"}, at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private ClientboundUpdateTagsPacket polydium$addMissingTags(ClientboundUpdateTagsPacket packet) {
        //~ if >= 26.3 'getTags()' -> 'tags()'
        var tags = new HashMap<>(packet.tags());
        tags.replaceAll(FlashbackTags::addMissing);
        return new ClientboundUpdateTagsPacket(tags);
    }
}
//?}
