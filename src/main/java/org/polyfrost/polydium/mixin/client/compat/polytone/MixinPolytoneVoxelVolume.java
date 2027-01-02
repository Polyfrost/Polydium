package org.polyfrost.polydium.mixin.client.compat.polytone;

//? if = 26.1 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.mehvahdjukaar.polytone.api.IShaderInputs;
import net.mehvahdjukaar.polytone.content.shaders.voxel.VoxelVolumeManager;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;

// Looks its uniforms up through raw OpenGL calls, which abort the game without an OpenGL context.
@Mixin(value = VoxelVolumeManager.class, remap = false)
public abstract class MixinPolytoneVoxelVolume {
    @WrapMethod(method = "appliesToShader")
    private boolean polydium$skipOnVulkan(IShaderInputs shader, Operation<Boolean> original) {
        return !VulkanActive.active && original.call(shader);
    }
}
*///?}
