package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;

@Mixin(ModelPart.class)
public interface ModelInstancingPartAccessor {
    @Accessor("cubes")
    List<ModelPart.Cube> polydium$cubes();

    @Accessor("children")
    Map<String, ModelPart> polydium$children();
}
//?}
