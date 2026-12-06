package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.4 && < 1.21.5 {
/*import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.CompiledShaderProgram;
import net.minecraft.client.renderer.ShaderProgram;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.minecraft.client.renderer.ShaderManager$CompilationCache")
public interface ShaderCompilationCacheAccessor {
    @Accessor("programs")
    Map<ShaderProgram, Optional<CompiledShaderProgram>> polydium$programs();

    @Invoker("getOrCompileProgram")
    CompiledShaderProgram polydium$getOrCompileProgram(ShaderProgram program) throws Exception;
}
*///?}
