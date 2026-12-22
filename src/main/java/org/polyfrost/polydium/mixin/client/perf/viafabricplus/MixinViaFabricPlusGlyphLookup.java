package org.polyfrost.polydium.mixin.client.perf.viafabricplus;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import org.polyfrost.polydium.client.perf.ViaFabricPlusGlyphs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {
    "com.viaversion.viafabricplus.features.v1_12_2.RenderableGlyphDiff",
    "com.viaversion.viafabricplus.features.font.RenderableGlyphDiff",
    "de.florianmichael.viafabricplus.fixes.data.RenderableGlyphDiff"
}, remap = false)
public abstract class MixinViaFabricPlusGlyphLookup {
    // Ordinal 0 is the unihex map, which is asked for every glyph when the target version is 1.20 or newer
    @WrapOperation(method = "isGlyphRenderable", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/ints/Int2ObjectMap;containsKey(I)Z", ordinal = 0, remap = false), remap = false, require = 0, expect = 0)
    private static boolean polydium$lookUpBit(Int2ObjectMap<?> glyphs, int codePoint, Operation<Boolean> original) {
        return ViaFabricPlusGlyphs.contains(glyphs, codePoint);
    }
}
