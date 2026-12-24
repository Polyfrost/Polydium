package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PreparedRenderType.class)
public interface PreparedRenderTypeNameAccessor {
    @Mutable
    @Accessor("name")
    void polydium$setName(String name);
}
*///?}
