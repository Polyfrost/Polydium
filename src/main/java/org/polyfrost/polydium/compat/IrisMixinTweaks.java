package org.polyfrost.polydium.compat;

import org.jspecify.annotations.Nullable;

import com.bawnorton.mixinsquared.adjuster.tools.AdjustableAnnotationNode;
import com.bawnorton.mixinsquared.api.MixinAnnotationAdjuster;
import com.bawnorton.mixinsquared.api.MixinCanceller;
//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
//?} else if >= 1.21.8 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
*///?}
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.MethodNode;
//? if >= 1.21.11 && < 26.3 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.util.Annotations;
*///?}

import java.util.List;

@SuppressWarnings("PreferKotlin") // rewrites Iris mixins while Mixin reads their configs
public final class IrisMixinTweaks implements MixinCanceller, MixinAnnotationAdjuster {
    private static final String COMPAT_PACKAGE = "org.polyfrost.polydium.mixin.client.perf.iris.";
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");
    //? if >= 1.21.11 && < 26.3
    /*private static final String TARGET_HANDLER = Type.getDescriptor(TargetHandler.class);*/

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return !IRIS && mixinClassName.startsWith(COMPAT_PACKAGE);
    }

    @Override
    public @Nullable AdjustableAnnotationNode adjust(List<String> targetClassNames, String mixinClassName, MethodNode handlerNode, AdjustableAnnotationNode annotationNode) {
        //? if >= 1.21.8 && iris {
        if (mixinClassName.equals("net.irisshaders.iris.mixin.vertices.immediate.MixinBufferSource")
                && handlerNode.name.equals("iris$redirectBegin")
                && annotationNode.is(/*? if >= 26.2 {*/WrapMethod/*?} else {*//*WrapOperation*//*?}*/.class)) {
            return null;
        }
        //?}
        //? if >= 1.21.11 && < 26.3 {
        /*// the gate strips Iris's mixins, so other mods' handlers targeting them would fail to apply
        if (IrisVulkanGate.applied && handlerNode.visibleAnnotations != null) {
            for (AnnotationNode annotation : handlerNode.visibleAnnotations) {
                if (annotation.desc.equals(TARGET_HANDLER) && Annotations.<String>getValue(annotation, "mixin").startsWith("net.irisshaders.iris."))
                    return null;
            }
        }
        *///?}
        return annotationNode;
    }
}
