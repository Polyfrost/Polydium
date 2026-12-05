package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.4 && < 1.21.8 {
/*import java.util.List;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
public interface PreparedTextOutputAccessor {
    @Accessor("glyphInstances")
    List<BakedGlyph.GlyphInstance> polydium$glyphInstances();

    @Accessor("effects")
    List<BakedGlyph.Effect> polydium$effects();

    @Accessor("effects")
    void polydium$setEffects(List<BakedGlyph.Effect> effects);

    @Accessor("x")
    float polydium$x();

    @Accessor("x")
    void polydium$setX(float x);

    @Accessor("y")
    float polydium$y();

    @Accessor("color")
    int polydium$color();

    @Accessor("drawShadow")
    boolean polydium$drawShadow();

    @Accessor("inverseDepth")
    boolean polydium$inverseDepth();
}
*///?}
