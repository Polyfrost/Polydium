package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import org.polyfrost.polydium.client.perf.ItemMesh;
import org.polyfrost.polydium.client.perf.ItemMeshes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFeatureRenderer.Submit.class)
public abstract class MixinItemMeshesPart implements ItemMeshes.Part {
    @Unique
    private ItemMeshes.Stack polydium$meshStack;
    @Unique
    private int polydium$meshStackSerial;
    @Unique
    private ItemMesh polydium$itemMesh;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void polydium$joinCurrentStack(CallbackInfo ci) {
        ItemMeshes.submitted((ItemFeatureRenderer.Submit) (Object) this, this);
    }

    @Override
    public void polydium$joinStack(ItemMeshes.Stack stack, int serial, ItemMesh mesh) {
        this.polydium$meshStack = stack;
        this.polydium$meshStackSerial = serial;
        this.polydium$itemMesh = mesh;
    }

    @Override
    public ItemMeshes.Stack polydium$stack() {
        return this.polydium$meshStack;
    }

    @Override
    public int polydium$stackSerial() {
        return this.polydium$meshStackSerial;
    }

    @Override
    public ItemMesh polydium$mesh() {
        return this.polydium$itemMesh;
    }
}
//?}
