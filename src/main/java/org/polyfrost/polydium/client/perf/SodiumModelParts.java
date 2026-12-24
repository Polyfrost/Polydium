package org.polyfrost.polydium.client.perf;

//? if sodium {
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.caffeinemc.mods.sodium.client.render.immediate.model.ModelCuboid;
import net.minecraft.client.model.geom.ModelPart;
import org.polyfrost.polydium.compat.Mods;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class SodiumModelParts {
    private static final VarHandle CUBOID = find(ModelPart.Cube.class, "sodium$cuboid", ModelCuboid.class);
    private static final VarHandle VALUES = find(Object2ObjectArrayMap.class, "value", Object[].class);
    private static final VarHandle SIZE = find(Object2ObjectArrayMap.class, "size", int.class);

    // skinlayers3d draws its 3D skin meshes from the part's own render(), so parts holding one must keep going through it.
    private static final VarHandle INJECTED_MESH = findOptional(ModelPart.class, "injectedMesh", "dev.tr7zw.skinlayers.api.Mesh");

    public static final boolean CUBOIDS = CUBOID != null;
    public static final boolean CHILD_ARRAYS = VALUES != null && SIZE != null;
    public static final boolean CRYSTAL_GLOW = Mods.loaded("crystalglow");

    private static final Set<ModelPart> FULL_RENDER = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private SodiumModelParts() {
    }

    public static ModelCuboid cuboid(ModelPart.Cube cube) {
        return (ModelCuboid) CUBOID.get(cube);
    }

    public static boolean hasInjectedMesh(ModelPart part) {
        return INJECTED_MESH != null && (Object) INJECTED_MESH.get(part) != null;
    }

    public static void keepFullRender(ModelPart part) {
        FULL_RENDER.add(part);
    }

    public static boolean needsFullRender(ModelPart part) {
        return hasInjectedMesh(part) || CRYSTAL_GLOW && FULL_RENDER.contains(part);
    }

    public static Object[] values(Object2ObjectArrayMap<?, ?> map) {
        return (Object[]) VALUES.get(map);
    }

    public static int size(Object2ObjectArrayMap<?, ?> map) {
        return (int) SIZE.get(map);
    }

    private static VarHandle findOptional(Class<?> owner, String name, String type) {
        try {
            return find(owner, name, Class.forName(type, false, SodiumModelParts.class.getClassLoader()));
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static VarHandle find(Class<?> owner, String name, Class<?> type) {
        try {
            return MethodHandles.privateLookupIn(owner, MethodHandles.lookup()).findVarHandle(owner, name, type);
        } catch (Throwable ignored) {
            return null;
        }
    }
}
//?}
