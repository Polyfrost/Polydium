package org.polyfrost.polydium.compat;

//? if < 26.2 {
/*//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
//?} else {
/^import net.minecraft.client.renderer.RenderType;
^///?}

public interface NametagType {
    RenderType polydium$forBackground();

    //? if < 1.21.11
    //RenderType polydium$forLetters();

    void polydium$setNametagRank(int rank);

    int polydium$nametagRank();
}
*///?}
