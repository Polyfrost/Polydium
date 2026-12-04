package org.polyfrost.polydium.mixin.client.compat.cwb;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(OptionInstance.class)
public interface OptionInstanceValueAccessor {
    @Accessor("value")
    Object polydium$getValue();

    @Accessor("value")
    void polydium$setValue(Object value);
}
