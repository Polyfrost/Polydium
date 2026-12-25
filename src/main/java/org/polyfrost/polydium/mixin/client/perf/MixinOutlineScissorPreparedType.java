package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 {
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import org.joml.Matrix4fc;
import org.polyfrost.polydium.client.perf.OutlineScissorModelView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(PreparedRenderType.class)
public abstract class MixinOutlineScissorPreparedType implements OutlineScissorModelView {
    @Unique
    private @Nullable Matrix4fc polydium$modelView;

    @Override
    public @Nullable Matrix4fc polydium$modelView() {
        return this.polydium$modelView;
    }

    @Override
    public void polydium$setModelView(@Nullable Matrix4fc modelView) {
        this.polydium$modelView = modelView;
    }
}
//?}
