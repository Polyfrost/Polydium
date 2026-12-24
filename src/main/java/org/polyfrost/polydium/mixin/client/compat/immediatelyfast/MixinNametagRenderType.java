package org.polyfrost.polydium.mixin.client.compat.immediatelyfast;

//? if < 26.2 {
/*//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Final;
//?} else {
/^import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
^///?}
import org.polyfrost.polydium.compat.NametagType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RenderType.class)
public abstract class MixinNametagRenderType implements NametagType {
    @Unique
    private RenderType polydium$backgroundType;
    @Unique
    private int polydium$backgroundRank;

    //? if >= 1.21.11 {
    @Unique
    private static final int POLYDIUM$SNEAKING = 8;

    @Shadow
    @Final
    private RenderSetup state;
    @Shadow
    @Final
    protected String name;

    @Shadow
    static RenderType create(String name, RenderSetup state) {
        throw new AssertionError();
    }
    //?} else {
    /^// A sneaking name's background is in front of its text here and writes depth, so it goes after all text (9 and 10)
    @Unique
    private static final int POLYDIUM$SNEAKING = 11;

    @Shadow
    private static RenderType.CompositeRenderType create(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderType.CompositeState state) {
        throw new AssertionError();
    }
    ^///?}

    @Override
    public RenderType polydium$forBackground() {
        if (polydium$backgroundType == null) {
            polydium$backgroundType = (RenderType) (Object) this;
            //? if >= 1.21.11 {
            polydium$rank(create(name, state), name);
            //?} else {
            /^if ((Object) this instanceof RenderType.CompositeRenderType type)
                polydium$rank(create(type.name, type.format(), type.mode(), type.bufferSize(), type.affectsCrumbling(), type.sortOnUpload(), type.state()), type.name);
            ^///?}
        }
        return polydium$backgroundType;
    }

    @Unique
    private void polydium$rank(RenderType type, String name) {
        ((NametagType) type).polydium$setBackgroundRank(name.contains("see_through") ? 7 : POLYDIUM$SNEAKING);
        polydium$backgroundType = type;
    }

    @Override
    public void polydium$setBackgroundRank(int rank) {
        polydium$backgroundRank = rank;
    }

    @Override
    public int polydium$backgroundRank() {
        return polydium$backgroundRank;
    }
}
*///?}
