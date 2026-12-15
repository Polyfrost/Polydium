package org.polyfrost.polydium.compat;

//? if = 1.21.1 || = 1.21.11 || = 26.3 {
/*import net.minecraft.client.Camera;
//? if < 26.3
import net.minecraft.client.renderer.GameRenderer;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.transformer.meta.MixinMerged;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;

public final class RimulibFov {
    public static final String CALLBACK_ID = "polydium$rimulibFov";
    //? if < 26.3 {
    private static final Class<?> TARGET = GameRenderer.class;
    private static final String MIXIN = "cyou.rimuru.rimulib.client.mixin.GameRendererMixin";
    //?} else {
    /^private static final Class<?> TARGET = Camera.class;
    private static final String MIXIN = "cyou.rimuru.rimulib.client.mixin.CameraMixin";
    ^///?}
    private static final MethodHandle HANDLER = findHandler();

    private RimulibFov() {
    }

    public static boolean active() {
        return HANDLER != null;
    }

    //? if = 1.21.1 {
    /^public static double apply(GameRenderer renderer, Camera camera, float partialTick, boolean useFovSetting, double fov) {
        if (HANDLER == null) return fov;
        CallbackInfoReturnable<Double> cir = new CallbackInfoReturnable<>(CALLBACK_ID, true, fov);
        try {
            HANDLER.invokeExact(renderer, camera, partialTick, useFovSetting, cir);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
        return cir.isCancelled() ? cir.getReturnValue() : fov;
    }
    ^///?} else if = 1.21.11 {
    public static float apply(GameRenderer renderer, Camera camera, float partialTick, boolean useFovSetting, float fov) {
        if (HANDLER == null) return fov;
        CallbackInfoReturnable<Float> cir = new CallbackInfoReturnable<>(CALLBACK_ID, true, fov);
        try {
            HANDLER.invokeExact(renderer, camera, partialTick, useFovSetting, cir);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
        return cir.isCancelled() ? cir.getReturnValue() : fov;
    }
    //?} else {
    /^public static float apply(Camera camera, float partialTick, float fov) {
        if (HANDLER == null) return fov;
        CallbackInfoReturnable<Float> cir = new CallbackInfoReturnable<>(CALLBACK_ID, true, fov);
        try {
            HANDLER.invokeExact(camera, partialTick, cir);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable t) {
            throw new RuntimeException(t);
        }
        return cir.isCancelled() ? cir.getReturnValue() : fov;
    }
    ^///?}

    private static MethodHandle findHandler() {
        for (Method method : TARGET.getDeclaredMethods()) {
            if (!method.getName().endsWith("$rimulib$cinematicFov")) continue;
            MixinMerged merged = method.getAnnotation(MixinMerged.class);
            if (merged == null || !MIXIN.equals(merged.mixin())) continue;
            try {
                method.setAccessible(true);
                return MethodHandles.lookup().unreflect(method);
            } catch (ReflectiveOperationException | RuntimeException e) {
                LoggerFactory.getLogger("Polydium").warn("Could not hook Rimulib's FOV handler", e);
            }
        }
        return null;
    }
}
*///?}
