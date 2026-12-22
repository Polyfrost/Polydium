package org.polyfrost.polydium.client.perf;

import net.minecraft.client.player.AbstractClientPlayer;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.ref.WeakReference;
import java.util.List;
import java.util.Map;

/**
 * Tells whether Essential's extra first person pass can draw anything. That pass renders the ROOT part only, which
 * hides every bone assigned to another part together with its children. Render thread only.
 */
public final class EssentialRootGeometry {
    private static final String COSMETICS = "gg.essential.cosmetics.";
    private static final String MODEL = "gg.essential.model.";

    private static final MethodHandle LIVE_STATE = liveState();
    private static final MethodHandle WEARABLES = getter(COSMETICS + "CosmeticsRenderState$Live", "wearablesManager");
    private static final MethodHandle MODELS = getter(COSMETICS + "WearablesManager", "getModels");
    private static final MethodHandle STATE = getter(COSMETICS + "WearablesManager", "getState");
    private static final MethodHandle BEDROCK_MODELS = getter(COSMETICS + "CosmeticsState", "getBedrockModels");
    private static final MethodHandle GEOMETRIES = getter(COSMETICS + "CosmeticsState", "getRenderGeometries");
    private static final MethodHandle COSMETIC_ID = getter("gg.essential.network.cosmetics.Cosmetic", "getId");
    private static final MethodHandle BONES = getter(MODEL + "BedrockModel", "getBones");
    private static final MethodHandle ROOT = getter(MODEL + "Bones", "getRoot");
    private static final MethodHandle CHILDREN = getter(MODEL + "Bone", "getChildModels");
    private static final MethodHandle PART = getter(MODEL + "Bone", "getPart");
    private static final MethodHandle BONE_ID = getter(MODEL + "Bone", "getId");

    private static WeakReference<Object> checkedState = new WeakReference<>(null);
    private static boolean checkedEmpty;

    private EssentialRootGeometry() {
    }

    /** False when anything is unknown. */
    public static boolean isEmpty(AbstractClientPlayer player) {
        try {
            Object wearables = (Object) WEARABLES.invokeExact((Object) LIVE_STATE.invokeExact((Object) player));
            if (wearables == null || ((Map<?, ?>) (Object) MODELS.invokeExact(wearables)).isEmpty()) {
                return true;
            }
            Object state = (Object) STATE.invokeExact(wearables);
            if (!checkedState.refersTo(state)) {
                checkedEmpty = isRootEmpty(state);
                checkedState = new WeakReference<>(state);
            }
            return checkedEmpty;
        } catch (Throwable unknownEssentialVersion) {
            return false;
        }
    }

    private static boolean isRootEmpty(Object state) throws Throwable {
        Map<?, ?> geometries = (Map<?, ?>) (Object) GEOMETRIES.invokeExact(state);
        for (Map.Entry<?, ?> model : ((Map<?, ?>) (Object) BEDROCK_MODELS.invokeExact(state)).entrySet()) {
            List<?> geometry = (List<?>) geometries.get((Object) COSMETIC_ID.invokeExact((Object) model.getKey()));
            Object bones = (Object) BONES.invokeExact((Object) model.getValue());
            if (geometry == null || !isBoneEmpty((Object) ROOT.invokeExact(bones), geometry)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isBoneEmpty(Object bone, List<?> geometry) throws Throwable {
        if (!((List<?>) geometry.get((int) (Integer) (Object) BONE_ID.invokeExact(bone))).isEmpty()) {
            return false;
        }
        for (Object child : (List<?>) (Object) CHILDREN.invokeExact(bone)) {
            if ((Object) PART.invokeExact(child) == null && !isBoneEmpty(child, geometry)) {
                return false;
            }
        }
        return true;
    }

    private static MethodHandle liveState() {
        try {
            return MethodHandles.publicLookup()
                    .unreflectConstructor(Class.forName(COSMETICS + "CosmeticsRenderState$Live").getConstructor(AbstractClientPlayer.class))
                    .asType(MethodType.methodType(Object.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError unknownEssentialVersion) {
            return null;
        }
    }

    private static MethodHandle getter(String owner, String name) {
        try {
            return MethodHandles.publicLookup()
                    .unreflect(Class.forName(owner).getMethod(name))
                    .asType(MethodType.methodType(Object.class, Object.class));
        } catch (ReflectiveOperationException | LinkageError unknownEssentialVersion) {
            return null;
        }
    }
}
