package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(Model.class)
public abstract class MixinModelPoseReset {
    @Unique
    private ModelPart @Nullable [] polydium$parts;

    @AllowInjector.OriginalCall(reason = "Iterates a cached array; the list iterator it replaces allocates each time")
    @WrapOperation(method = "resetPose", at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;"))
    private Iterator<ModelPart> polydium$resetFromArray(List<ModelPart> allParts, Operation<Iterator<ModelPart>> original) {
        ModelPart[] parts = this.polydium$parts;
        if (parts == null) {
            this.polydium$parts = parts = allParts.toArray(new ModelPart[0]);
        }
        for (ModelPart part : parts) {
            part.resetPose();
        }
        return Collections.emptyIterator();
    }
}
//?} else {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.model.AllayModel;
import net.minecraft.client.model.ArmadilloModel;
import net.minecraft.client.model.BatModel;
import net.minecraft.client.model.BreezeModel;
import net.minecraft.client.model.CamelModel;
import net.minecraft.client.model.FrogModel;
import net.minecraft.client.model.SnifferModel;
import net.minecraft.client.model.VexModel;
import net.minecraft.client.model.WardenModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.stream.Stream;

@Mixin({AllayModel.class, ArmadilloModel.class, BatModel.class, BreezeModel.class, CamelModel.class, FrogModel.class, SnifferModel.class, VexModel.class, WardenModel.class})
public abstract class MixinModelPoseReset {
    @Unique
    private @Nullable ModelPart polydium$partsRoot;

    @Unique
    private ModelPart @Nullable [] polydium$parts;

    @WrapOperation(method = "setupAnim", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/geom/ModelPart;getAllParts()Ljava/util/stream/Stream;"), require = 0)
    private Stream<ModelPart> polydium$resetFromArray(ModelPart root, Operation<Stream<ModelPart>> original) {
        ModelPart[] parts = this.polydium$parts;
        if (parts == null || this.polydium$partsRoot != root) {
            this.polydium$parts = parts = original.call(root).toArray(ModelPart[]::new);
            this.polydium$partsRoot = root;
        }
        for (ModelPart part : parts) {
            part.resetPose();
        }
        return Stream.empty();
    }
}
*///?}
