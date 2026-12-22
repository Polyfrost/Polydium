package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.compat.Mods;
import org.slf4j.LoggerFactory;

public final class EtfHandSkin {
    private static final MethodHandle GET_ORIGINAL;
    // Null on ETF versions that key the skins by player UUID alone
    private static final MethodHandle NEW_KEY;

    static {
        MethodHandle getOriginal = null, newKey = null;
        if (Mods.loaded("entity_texture_features")) {
            try {
                ClassLoader loader = EtfHandSkin.class.getClassLoader();
                Class<?> texture = Class.forName("traben.entity_texture_features.features.player.ETFPlayerTexture", false, loader);
                MethodHandles.Lookup lookup = MethodHandles.lookup();
                for (Class<?> nested : texture.getDeclaredClasses()) {
                    if (nested.getSimpleName().equals("Key")) {
                        newKey = lookup.findConstructor(nested, MethodType.methodType(void.class, UUID.class, Identifier.class))
                            .asType(MethodType.methodType(Object.class, UUID.class, Identifier.class));
                    }
                }
                getOriginal = lookup.findVirtual(texture, "getOriginal", MethodType.methodType(Identifier.class))
                    .asType(MethodType.methodType(Identifier.class, Object.class));
            } catch (ReflectiveOperationException | RuntimeException e) {
                LoggerFactory.getLogger("polydium/perf").info("ETF hand skin lookup disabled: {}", e.toString());
            }
        }
        GET_ORIGINAL = getOriginal;
        NEW_KEY = newKey;
    }

    private EtfHandSkin() {
    }

    /** The local player's entry if it is for {@code skin}, or null when the caller has to search all of them. */
    public static Collection<?> find(Map<?, ?> skins, Identifier skin) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (GET_ORIGINAL == null || player == null) {
            return null;
        }
        try {
            Object key = NEW_KEY == null ? player.getUUID() : (Object) NEW_KEY.invokeExact(player.getUUID(), skin);
            Object own = skins.get(key);
            return own != null && skin.equals((Identifier) GET_ORIGINAL.invokeExact(own)) ? List.of(own) : null;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
//?}
