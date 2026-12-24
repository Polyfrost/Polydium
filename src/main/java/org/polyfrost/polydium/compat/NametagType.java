package org.polyfrost.polydium.compat;

//? if < 26.2 {
/*//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/^import net.minecraft.client.renderer.RenderType;
^///?}

public interface NametagType {
    int NONE = 0;
    int SEE_THROUGH = 1;
    int SNEAKING = 3;

    RenderType polydium$forNametag(int pass);

    void polydium$setPass(int pass);

    int polydium$pass();
}
*///?}
