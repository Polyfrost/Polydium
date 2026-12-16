package org.polyfrost.polydium.mixin.client.fix;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("ALL")
    static Map<String, KeyMapping> polydium$all() {
        throw new AssertionError();
    }

    @Accessor("key")
    InputConstants.Key polydium$key();
}
