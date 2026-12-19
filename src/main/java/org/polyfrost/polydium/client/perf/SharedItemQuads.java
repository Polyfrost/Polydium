package org.polyfrost.polydium.client.perf;

//? if >= 1.21.5 && < 26.3 {
/*import java.util.List;
import net.minecraft.client./^? if >= 26.1 {^/resources.model.geometry/^?} else {^//^renderer.block.model^//^?}^/.BakedQuad;

public interface SharedItemQuads {
    default void polydium$shareQuads(List<BakedQuad> shared) {
        throw new UnsupportedOperationException();
    }
}
*///?}
