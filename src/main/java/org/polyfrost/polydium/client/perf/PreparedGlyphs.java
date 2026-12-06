package org.polyfrost.polydium.client.perf;

//? if >= 1.21.4 && < 1.21.8 {
/*import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.polyfrost.polydium.mixin.client.perf.PreparedTextOutputAccessor;

public record PreparedGlyphs(List<BakedGlyph.GlyphInstance> glyphs, List<BakedGlyph.Effect> effects, float endX) {
    public static PreparedGlyphs of(PreparedTextOutputAccessor output) {
        List<BakedGlyph.Effect> effects = output.polydium$effects();
        return new PreparedGlyphs(List.copyOf(output.polydium$glyphInstances()), effects == null ? null : List.copyOf(effects), output.polydium$x());
    }

    public void replay(PreparedTextOutputAccessor output) {
        output.polydium$glyphInstances().addAll(this.glyphs);
        if (this.effects != null) {
            output.polydium$setEffects(new ArrayList<>(this.effects));
        }
        output.polydium$setX(this.endX);
    }
}
*///?}
