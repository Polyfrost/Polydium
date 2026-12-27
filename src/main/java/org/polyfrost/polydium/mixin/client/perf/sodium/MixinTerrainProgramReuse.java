package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.11 && < 26.1 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.client.gl.shader.GlProgram;
import net.caffeinemc.mods.sodium.client.gl.shader.GlShader;
import net.caffeinemc.mods.sodium.client.render.chunk.ShaderChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import org.lwjgl.opengl.GL20C;
import org.polyfrost.polydium.client.perf.TerrainPrograms;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Mixin(value = ShaderChunkRenderer.class, remap = false)
public abstract class MixinTerrainProgramReuse {
    @Shadow
    @Final
    private Map<ChunkShaderOptions, GlProgram<ChunkShaderInterface>> programs;

    @Unique
    private final Map<ChunkShaderOptions, TerrainPrograms.Linked> polydium$linked = new HashMap<>();

    @WrapOperation(method = "createShader", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/gl/shader/GlProgram$Builder;link(Ljava/util/function/Function;)Lnet/caffeinemc/mods/sodium/client/gl/shader/GlProgram;"))
    private GlProgram<ChunkShaderInterface> polydium$reuseProgram(GlProgram.Builder builder, Function<ShaderBindingContext, ChunkShaderInterface> factory,
            Operation<GlProgram<ChunkShaderInterface>> original, String path, ChunkShaderOptions options,
            @Local(ordinal = 0) GlShader vertexShader, @Local(ordinal = 1) GlShader fragmentShader) {
        // read back from OpenGL, so patches that other mods make at any point before the compile count as a change
        String vertexSource = GL20C.glGetShaderSource(vertexShader.handle());
        String fragmentSource = GL20C.glGetShaderSource(fragmentShader.handle());
        TerrainPrograms.Linked linked = TerrainPrograms.take(options, vertexSource, fragmentSource);
        if (linked == null) {
            linked = new TerrainPrograms.Linked(original.call(builder, factory), vertexSource, fragmentSource);
        } else {
            GL20C.glDeleteProgram(((GlProgramBuilderAccessor) builder).polydium$program());
        }
        this.polydium$linked.put(options, linked);
        return linked.program;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Inject(method = "delete", at = @At("HEAD"))
    private void polydium$parkPrograms(CommandList commandList, CallbackInfo ci) {
        // a renderer that never drew has nothing newer than what is parked
        if (this.polydium$linked.isEmpty()) return;
        // a program another mod swapped in stays in the map, where Sodium deletes it
        this.polydium$linked.entrySet().removeIf(entry -> this.programs.get(entry.getKey()) != entry.getValue().program);
        this.programs.keySet().removeAll(this.polydium$linked.keySet());
        TerrainPrograms.park(this.polydium$linked);
        this.polydium$linked.clear();
    }
}
*///?}
