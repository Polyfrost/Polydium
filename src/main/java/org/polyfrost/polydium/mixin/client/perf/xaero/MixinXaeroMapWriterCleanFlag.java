package org.polyfrost.polydium.mixin.client.perf.xaero;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.client.perf.XaeroChunkClean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.lang.reflect.Field;

// The map writer reads its own "chunk is clean" flag by reflection for every chunk it visits
@Pseudo
@Mixin(targets = "xaero.map.MapWriter", remap = false)
public abstract class MixinXaeroMapWriterCleanFlag {
    @WrapOperation(method = "writeChunk", at = @At(value = "INVOKE", target = "Ljava/lang/reflect/Field;get(Ljava/lang/Object;)Ljava/lang/Object;", remap = false), remap = false, require = 0, expect = 0)
    private Object polydium$inline$readCleanFlag(Field field, Object chunk, Operation<Object> original) {
        if (XaeroChunkClean.AVAILABLE) return XaeroChunkClean.get(chunk);
        return original.call(field, chunk);
    }
}
