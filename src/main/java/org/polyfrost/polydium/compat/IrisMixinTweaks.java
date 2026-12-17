package org.polyfrost.polydium.compat;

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
//? if >= 1.21.11 && < 26.2 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import com.bawnorton.mixinsquared.adjuster.tools.type.MatchCountAnnotationNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.spongepowered.asm.util.Annotations;
*///?}

import java.util.List;

public final class IrisMixinTweaks implements MixinCanceller, MixinAnnotationAdjuster {
    private static final String COMPAT_PACKAGE = "org.polyfrost.polydium.mixin.client.perf.iris.";
    private static final boolean IRIS = FabricLoader.getInstance().isModLoaded("iris");

    @Override
    public boolean shouldCancel(List<String> targetClassNames, String mixinClassName) {
        return !IRIS && mixinClassName.startsWith(COMPAT_PACKAGE);
    }

    @Override
    public AdjustableAnnotationNode adjust(List<String> targetClassNames, String mixinClassName, MethodNode handlerNode, AdjustableAnnotationNode annotationNode) {
        //? if >= 1.21.11 && < 26.2 {
        /*if (IrisVulkanGate.applied && annotationNode instanceof MatchCountAnnotationNode injector && targetsIrisHandler(handlerNode)) {
            injector.setRequire(0);
            injector.setExpect(0);
            return annotationNode;
        }
        *///?}
        //? if >= 1.21.8 && iris {
        if (mixinClassName.equals("net.irisshaders.iris.mixin.vertices.immediate.MixinBufferSource")
                && handlerNode.name.equals("iris$redirectBegin")
                && annotationNode.is(/*? if >= 26.2 {*/WrapMethod/*?} else {*//*WrapOperation*//*?}*/.class)) {
            return null;
        }
        //?}
        return annotationNode;
    }

    //? if >= 1.21.11 && < 26.2 {
    /*private static boolean targetsIrisHandler(MethodNode handlerNode) {
        AnnotationNode targetHandler = Annotations.getVisible(handlerNode, TargetHandler.class);
        if (targetHandler == null)
            return false;
        String mixin = Annotations.getValue(targetHandler, "mixin");
        return mixin != null && mixin.startsWith("net.irisshaders.iris.");
    }
    *///?}
}
