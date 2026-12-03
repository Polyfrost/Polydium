package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
//?} else
//import net.minecraft.client.gui.render.state.GuiElementRenderState;
import org.polyfrost.polydium.client.perf.GuiItemGlint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

//~ if < 26.1 'renderer.state.gui.' -> 'gui.render.state.'
@Mixin(targets = "net.minecraft.client.renderer.state.gui.GuiRenderState$Node")
public class MixinGuiItemGlintLayer {
    @Shadow
    public List<GuiElementRenderState> elementStates;

    //~ if < 26.1 '"addGuiElement"' -> '"submitGuiElement"'
    @ModifyExpressionValue(method = "addGuiElement", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean polydium$addGlint(boolean added, @Local(argsOnly = true) GuiElementRenderState element) {
        GuiElementRenderState glint = GuiItemGlint.take(element);
        if (glint != null) {
            this.elementStates.add(glint);
        }
        return added;
    }
}
//?}
