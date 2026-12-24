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
    private RenderType polydium$nametagType;
    @Unique
    private int polydium$nametagRank;

    //? if >= 1.21.11 {
    @Unique
    private static final int POLYDIUM$SNEAKING = 2;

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
    /^// A sneaking name's background is in front of its text here and writes depth, so it goes after all text (8 and 16)
    @Unique
    private static final int POLYDIUM$SNEAKING = 17;

    @Shadow
    private static RenderType.CompositeRenderType create(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderType.CompositeState state) {
        throw new AssertionError();
    }
    ^///?}

    @Override
    public RenderType polydium$forNametag() {
        if (polydium$nametagType == null) {
            polydium$nametagType = (RenderType) (Object) this;
            //? if >= 1.21.11 {
            RenderSetup.TextureBinding texture = name.startsWith("text") ? state.textures.get("Sampler0") : null;
            if (texture != null && polydium$drawsBackground(texture.location())) polydium$rank(create(name, state), name);
            //?} else {
            /^if ((Object) this instanceof RenderType.CompositeRenderType type && type.name.startsWith("text") && polydium$drawsBackground(type.state().textureState.cutoutTexture().orElse(null)))
                polydium$rank(create(type.name, type.format(), type.mode(), type.bufferSize(), type.affectsCrumbling(), type.sortOnUpload(), type.state()), type.name);
            ^///?}
        }
        return polydium$nametagType;
    }

    @Unique
    private static boolean polydium$drawsBackground(Object texture) {
        return "minecraft:default/0".equals(String.valueOf(texture));
    }

    @Unique
    private void polydium$rank(RenderType type, String name) {
        ((NametagType) type).polydium$setNametagRank(name.contains("see_through") ? 1 : POLYDIUM$SNEAKING);
        polydium$nametagType = type;
    }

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
