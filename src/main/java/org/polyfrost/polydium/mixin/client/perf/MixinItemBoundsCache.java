package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.item.ItemStackRenderState;
//? if >= 26.1 {
import net.minecraft.client.resources.model.cuboid.ItemTransform;
//?} else {
/*import net.minecraft.client.renderer.block.model.ItemTransform;
*///?}
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.polyfrost.lint.annotations.AllowInjector;
import org.polyfrost.polydium.client.perf.ItemBoundsCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemStackRenderState.class)
public class MixinItemBoundsCache {
    //? if < 26.1 {
    /*@Unique
    private static final Matrix4f polydium$NO_LOCAL_TRANSFORM = new Matrix4f();

    *///?}
    @Shadow
    ItemDisplayContext displayContext;
    @Shadow
    private int activeLayerCount;
    @Shadow
    private AABB cachedModelBoundingBox;
    @Shadow
    private ItemStackRenderState.LayerRenderState[] layers;

    @AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "getModelBoundingBox")
    private AABB polydium$cachedModelBounds(Operation<AABB> original) {
        if (this.cachedModelBoundingBox != null
                || this.activeLayerCount != 1
                || !RenderSystem.isOnRenderThread()
                || !ItemBoundsCache.isPlainLayer(this.layers[0])) {
            return original.call();
        }
        ItemStackRenderState.LayerRenderState layer = this.layers[0];
        boolean leftHand = this.displayContext.leftHand();
        //? if >= 26.1 {
        Matrix4f localTransform = layer.localTransform;
        ItemTransform transform = layer.itemTransform;
        //?} else {
        /*Matrix4f localTransform = polydium$NO_LOCAL_TRANSFORM;
        ItemTransform transform = layer.transform;
        *///?}
        AABB bounds = ItemBoundsCache.find(layer.extents, transform, leftHand, localTransform);
        if (bounds != null) {
            this.cachedModelBoundingBox = bounds;
            return bounds;
        }
        bounds = original.call();
        ItemBoundsCache.store(bounds, layer.extents, transform, leftHand, localTransform);
        return bounds;
    }
}
//?}
