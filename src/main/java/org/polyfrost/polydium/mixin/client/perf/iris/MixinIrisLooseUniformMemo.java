package org.polyfrost.polydium.mixin.client.perf.iris;

//? if iris && >= 26.3 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.irisshaders.iris.opengl.GlLooseUniforms;
import net.irisshaders.iris.pipeline.transform.Std140Type;
import org.lwjgl.system.MemoryStack;
import org.polyfrost.polydium.client.perf.IrisUniformMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.opengl.GlLooseUniforms", remap = false)
public abstract class MixinIrisLooseUniformMemo {
    @Unique
    private final IrisUniformMemo polydium$memo = new IrisUniformMemo();

    // GL keeps uniform values per program, and each program has exactly one GlLooseUniforms.
    @WrapWithCondition(method = "upload(Ljava/util/Map;Ljava/nio/ByteBuffer;Ljava/util/Set;)V", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/opengl/GlLooseUniforms;upload(Ljava/lang/String;Lnet/irisshaders/iris/pipeline/transform/Std140Type;IILjava/nio/ByteBuffer;Lorg/lwjgl/system/MemoryStack;)V"), remap = false, require = 0, expect = 0)
    private boolean polydium$uploadChanged(GlLooseUniforms self, String name, Std140Type type, int dimension, int offset, ByteBuffer data, MemoryStack stack) {
        return this.polydium$memo.changed(name, data, offset, type.size());
    }
}
//?}
