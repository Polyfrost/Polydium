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
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.compat.NametagType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RenderType.class)
public abstract class MixinNametagRenderType implements NametagType {
    @Unique
    private @Nullable RenderType polydium$background;
    @Unique
    private int polydium$nametagRank;

    //? if >= 1.21.11 {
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

    @Override
    public RenderType polydium$forBackground() {
        if (polydium$background == null) {
            polydium$background = create(name, state);
            polydium$background.polydium$setNametagRank(name.contains("see_through") ? 7 : 8);
        }
        return polydium$background;
    }
    //?} else {
    /^@Unique
    private @Nullable RenderType polydium$letters;

    @Shadow
    private static RenderType.CompositeRenderType create(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderType.CompositeState state) {
        throw new AssertionError();
    }

    @Override
    public RenderType polydium$forBackground() {
        if (polydium$background == null) polydium$background = polydium$copy(5, 9);
        return polydium$background;
    }

    @Override
    public RenderType polydium$forLetters() {
        if (polydium$letters == null) polydium$letters = polydium$copy(4, 8);
        return polydium$letters;
    }

    // The rank is added to ImmediatelyFast's order (custom font 1, minecraft font and background 2). This gives the
    // game's own order after mob layers (up to 4): faint letters 5 and 6, their background 7, letters 9 and 10, and
    // a sneaking name's background 11, because it is in front of its letters and writes depth.
    @Unique
    private RenderType polydium$copy(int seeThroughRank, int normalRank) {
        if (!((Object) this instanceof RenderType.CompositeRenderType type)) return (RenderType) (Object) this;
        RenderType copy = create(type.name, type.format(), type.mode(), type.bufferSize(), type.affectsCrumbling(), type.sortOnUpload(), type.state());
        copy.polydium$setNametagRank(type.name.contains("see_through") ? seeThroughRank : normalRank);
        return copy;
    }
    ^///?}

    @Override
    public void polydium$setNametagRank(int rank) {
        polydium$nametagRank = rank;
    }

    @Override
    public int polydium$nametagRank() {
        return polydium$nametagRank;
    }
}
*///?}
