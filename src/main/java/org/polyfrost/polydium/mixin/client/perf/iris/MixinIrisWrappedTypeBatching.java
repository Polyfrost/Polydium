package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.irisshaders.iris.layer.RenderingWrapper;
import net.irisshaders.iris.layer.WrappedPreparedRenderType;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.layer.OuterWrappedRenderType", remap = false)
public class MixinIrisWrappedTypeBatching {
    @Unique
    private static final Map<Class<?>, Map<String, String>> polydium$names = new ConcurrentHashMap<>();

    // The wrapper is not a record component, so types that differ only in it compare equal and share one draw.
    // The name is compared by both the record and RenderTypeEquality, and is otherwise only a debug label.
    @WrapOperation(method = "prepare", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/layer/WrappedPreparedRenderType;setRenderWrapper(Lnet/irisshaders/iris/layer/RenderingWrapper;)V"), require = 0)
    private void polydium$nameAfterWrapper(WrappedPreparedRenderType prepared, RenderingWrapper wrapper, Operation<Void> original) {
        original.call(prepared, wrapper);
        if (wrapper != null && (Object) prepared instanceof PreparedRenderType type && prepared instanceof PreparedRenderTypeNameAccessor accessor) {
            Map<String, String> names = polydium$names.computeIfAbsent(wrapper.getClass(), key -> new ConcurrentHashMap<>());
            String name = names.get(type.name());
            if (name == null) {
                name = wrapper.getClass().getName() + ':' + type.name();
                names.put(type.name(), name);
            }
            accessor.polydium$setName(name);
        }
    }
}
*///?}
