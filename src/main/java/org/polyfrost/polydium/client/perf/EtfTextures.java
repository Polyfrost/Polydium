//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.compat.Mods;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Optional;

// Entity Texture Features draws a whole model again, right after its root part, for emissive and enchanted textures
final class EtfTextures {
    static final boolean LOADED = Mods.loaded("entity_texture_features");

    private static final MethodHandle ID, MANAGER, PARSE, EMISSIVE, ENCHANTED;

    static {
        MethodHandle id = null, manager = null, parse = null, emissive = null, enchanted = null;
        if (LOADED) {
            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                ClassLoader loader = EtfTextures.class.getClassLoader();
                String root = "traben.entity_texture_features.";
                Class<?> layer = Class.forName(root + "utils.ETFRenderLayerWithTexture", false, loader);
                Class<?> managers = Class.forName(root + "features.ETFManager", false, loader);
                Class<?> texture = Class.forName(root + "features.texture_handlers.ETFTexture", false, loader);
                MethodType flag = MethodType.methodType(boolean.class, Object.class);
                id = lookup.findVirtual(layer, "etf$getId", MethodType.methodType(Optional.class)).asType(MethodType.methodType(Optional.class, Object.class));
                manager = lookup.findStatic(managers, "getInstance", MethodType.methodType(managers)).asType(MethodType.methodType(Object.class));
                parse = lookup.findVirtual(managers, "parseETFTexture", MethodType.methodType(texture, Identifier.class)).asType(MethodType.methodType(Object.class, Object.class, Object.class));
                emissive = lookup.findVirtual(texture, "isEmissive", MethodType.methodType(boolean.class)).asType(flag);
                enchanted = lookup.findVirtual(texture, "isEnchanted", MethodType.methodType(boolean.class)).asType(flag);
            } catch (ReflectiveOperationException | RuntimeException e) {
                enchanted = null;
                LoggerFactory.getLogger("polydium/perf").warn("Cannot ask Entity Texture Features about its textures, so no mob is drawn from a GPU mesh: {}", e.toString());
            }
        }
        ID = id;
        MANAGER = manager;
        PARSE = parse;
        EMISSIVE = emissive;
        ENCHANTED = enchanted;
    }

    private EtfTextures() {
    }

    // Replaced when the mod forgets what it knew about every texture
    static Object manager() {
        if (ENCHANTED == null) {
            return null;
        }
        try {
            return (Object) MANAGER.invokeExact();
        } catch (Throwable t) {
            return null;
        }
    }

    // Unknown counts as yes
    static boolean redraws(RenderType type) {
        if (!LOADED) {
            return false;
        }
        if (ENCHANTED == null) {
            return true;
        }
        try {
            Optional<?> id = (Optional<?>) ID.invokeExact((Object) type);
            if (id.isEmpty()) {
                return false;
            }
            Object texture = (Object) PARSE.invokeExact((Object) MANAGER.invokeExact(), (Object) id.get());
            return texture != null && ((boolean) EMISSIVE.invokeExact(texture) || (boolean) ENCHANTED.invokeExact(texture));
        } catch (Throwable t) {
            return true;
        }
    }
}
//?}
