package org.polyfrost.polydium.mixin.client.compat.flashback;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.HashMap;
import java.util.List;
import net.minecraft.core.HolderLookup.RegistryLookup;
import net.minecraft.core.Registry.PendingTags;
import net.minecraft.core.RegistryAccess;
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

    // class_3503.method_61313 is TagLoader.buildUpdatedLookups in intermediary
    @WrapOperation(method = "tryUpdateRegistries", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/tags/TagLoader;buildUpdatedLookups(Lnet/minecraft/core/RegistryAccess$Frozen;Ljava/util/List;)Ljava/util/List;"),
            @At(value = "INVOKE", target = "Lnet/minecraft/class_3503;method_61313(Lnet/minecraft/class_5455$class_6890;Ljava/util/List;)Ljava/util/List;")
    }, remap = false, require = 0)
    private List<RegistryLookup<?>> polydium$createReferencedTags(RegistryAccess.Frozen registries, List<PendingTags<?>> alreadyApplied, Operation<List<RegistryLookup<?>>> original) {
        if (!alreadyApplied.isEmpty()) alreadyApplied.clear();
        return original.call(registries, alreadyApplied).stream().<RegistryLookup<?>>map(FlashbackTags::createMissing).toList();
    }
}
//?}
