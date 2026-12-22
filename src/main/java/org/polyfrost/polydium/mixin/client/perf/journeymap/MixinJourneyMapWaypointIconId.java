//~ identifier
package org.polyfrost.polydium.mixin.client.perf.journeymap;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

// JourneyMap parses the icon id from its string many times per waypoint
@Pseudo
@Mixin(targets = "journeymap.common.waypoint.WaypointIcon", remap = false)
public abstract class MixinJourneyMapWaypointIconId {
    // Transient because JourneyMap saves this class with Gson
    @Unique
    private transient Map.Entry<String, Identifier> polydium$parsed;

    @WrapOperation(method = "getIdentifier", at = @At(value = "INVOKE", target = "Lnet/minecraft/resources/Identifier;tryParse(Ljava/lang/String;)Lnet/minecraft/resources/Identifier;", remap = true), remap = false, require = 0, expect = 0)
    private Identifier polydium$parseOnce(String id, Operation<Identifier> original) {
        Map.Entry<String, Identifier> parsed = this.polydium$parsed;
        if (parsed != null && parsed.getKey().equals(id)) return parsed.getValue();
        Identifier identifier = original.call(id);
        if (identifier != null) this.polydium$parsed = Map.entry(id, identifier);
        return identifier;
    }
}
