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
    private int polydium$pass;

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
    //?} else {
    /^@Shadow
    private static RenderType.CompositeRenderType create(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize, boolean affectsCrumbling, boolean sortOnUpload, RenderType.CompositeState state) {
        throw new AssertionError();
    }
    ^///?}

    @Override
    public RenderType polydium$forNametag(int pass) {
        if (polydium$nametagType == null) {
            polydium$nametagType = (RenderType) (Object) this;
            //? if >= 1.21.11 {
            if (name.startsWith("text")) {
                polydium$nametagType = create(name, state);
                ((NametagType) polydium$nametagType).polydium$setPass(pass);
            }
            //?} else {
            /^if ((Object) this instanceof RenderType.CompositeRenderType type && type.name.startsWith("text")) {
                polydium$nametagType = create(type.name, type.format(), type.mode(), type.bufferSize(), type.affectsCrumbling(), type.sortOnUpload(), type.state());
                ((NametagType) polydium$nametagType).polydium$setPass(pass);
            }
            ^///?}
        }
        return polydium$nametagType;
    }

    @Override
    public void polydium$setPass(int pass) {
        polydium$pass = pass;
    }

    @Override
    public int polydium$pass() {
        return polydium$pass;
    }
}
*///?}
