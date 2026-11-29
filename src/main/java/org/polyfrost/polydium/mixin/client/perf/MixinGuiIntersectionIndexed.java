package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.navigation.ScreenRectangle;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.ScreenArea;
//?} else {
/*import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.ScreenArea;
*///?}
import org.polyfrost.polydium.client.perf.GuiAreaIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.RandomAccess;

@Mixin(GuiRenderState.class)
public class MixinGuiIntersectionIndexed {
    @Unique
    private final IdentityHashMap<List<?>, GuiAreaIndex> polydium$areaIndices = new IdentityHashMap<>();
    @Unique
    private final ArrayDeque<GuiAreaIndex> polydium$spareAreaIndices = new ArrayDeque<>();

    @WrapMethod(method = "hasIntersection")
    private boolean polydium$indexedIntersection(ScreenRectangle rectangle, List<? extends ScreenArea> areas, Operation<Boolean> original) {
        if (!(areas instanceof RandomAccess)) {
            return original.call(rectangle, areas);
        }
        if (areas.size() >= GuiAreaIndex.MIN_SIZE) {
            GuiAreaIndex index = polydium$areaIndices.get(areas);
            if (index == null) {
                index = polydium$spareAreaIndices.isEmpty() ? new GuiAreaIndex() : polydium$spareAreaIndices.pop();
                polydium$areaIndices.put(areas, index);
            }
            return index.intersects(areas, rectangle);
        }
        for (int i = 0; i < areas.size(); i++) {
            ScreenRectangle bounds = areas.get(i).bounds();
            if (bounds != null && bounds.intersects(rectangle)) {
                return true;
            }
        }
        return false;
    }

    @Inject(method = "reset", at = @At("HEAD"))
    private void polydium$clearAreaIndices(CallbackInfo ci) {
        for (GuiAreaIndex index : polydium$areaIndices.values()) {
            index.clear();
            polydium$spareAreaIndices.push(index);
        }
        polydium$areaIndices.clear();
    }
}
//?}
