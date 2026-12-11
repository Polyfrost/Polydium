package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.client.gl.device.DrawCommandList;
import net.caffeinemc.mods.sodium.client.gl.device.MultiDrawBatch;
import net.caffeinemc.mods.sodium.client.gl.tessellation.GlIndexType;
import net.caffeinemc.mods.sodium.client.gl.tessellation.GlPrimitiveType;
import net.caffeinemc.mods.sodium.client.gl.tessellation.GlTessellation;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.SodiumGlIndirect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer", remap = false)
public abstract class MixinGlIndirectLegacyDraw {
    @WrapOperation(method = "executeDrawBatch", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/gl/device/DrawCommandList;multiDrawElementsBaseVertex(Lnet/caffeinemc/mods/sodium/client/gl/device/MultiDrawBatch;Lnet/caffeinemc/mods/sodium/client/gl/tessellation/GlIndexType;)V"))
    private static void polydium$drawIndirect(DrawCommandList drawCommandList, MultiDrawBatch batch, GlIndexType indexType, Operation<Void> original,
                                              CommandList commandList, GlTessellation tessellation) {
        GlPrimitiveType primitive = tessellation.getPrimitiveType();
        if (!PolydiumToggles.glIndirectTerrain || primitive == GlPrimitiveType.PATCHES || batch.size == 0 || !SodiumGlIndirect.supported()) {
            original.call(drawCommandList, batch, indexType);
            return;
        }

        SodiumGlIndirect.multiDrawElementsIndirect(primitive.getId(), indexType.getFormatId(), indexType.getStride(),
                batch.pElementPointer, batch.pElementCount, batch.pBaseVertex, batch.size);
    }
}
*///?}
