package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 {
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Shield Status marks every GUI shield as animated so its cooldown colour stays current, which redraws the
 * shield into the item atlas every frame. Adding the shield's current look to its model identity instead
 * redraws it only when that look changes.
 */
public final class ShieldStatusGuiKey {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");
    private static final int MAX_CACHED = 512;
    private static final Map<Object, String> IDENTITY_TEXT = new HashMap<>();

    private static boolean failed;
    private static MethodHandle modEnabled;
    private static MethodHandle checkDisplayContext;
    private static MethodHandle extract;
    private static MethodHandle tintedColor;
    private static MethodHandle shieldSheet;
    private static MethodHandle banner;
    private static MethodHandle rgb;
    private static Object state;

    private ShieldStatusGuiKey() {
    }

    public record Key(int color, Object sheet, Object banner) {
    }

    /** Shield Status' own shield test, {@code identity.toString().contains("shield")}, cached per identity. */
    public static String identityText(Object identity, Function<Object, String> toString) {
        if (!(identity instanceof List<?> elements)) return toString.apply(identity);
        String cached = IDENTITY_TEXT.get(elements);
        if (cached != null) return cached;
        String text = toString.apply(identity).contains("shield") ? "shield" : "";
        if (IDENTITY_TEXT.size() >= MAX_CACHED) IDENTITY_TEXT.clear();
        IDENTITY_TEXT.put(new ArrayList<>(elements), text);
        return text;
    }

    public static void append(TrackingItemStackRenderState item) {
        Object identity = item.getModelIdentity();
        if (identityText(identity, Object::toString).isEmpty()) return;
        Key key = current();
        if (key != null) item.appendModelIdentityElement(key);
    }

    public static boolean keyed(Object identity) {
        return identity instanceof List<?> elements && !elements.isEmpty() && elements.getLast() instanceof Key;
    }

    private static Key current() {
        if (failed) return null;
        try {
            if (state == null) init();
            if (!(boolean) modEnabled.invoke()) return null;
            // Same player pick Shield Status makes when it draws a GUI shield
            checkDisplayContext.invoke(ItemDisplayContext.GUI);
            extract.invoke(state);
            Object color = tintedColor.invoke(state);
            return new Key(color == null ? -1 : (int) rgb.invoke(color), shieldSheet.invoke(state), banner.invoke(state));
        } catch (Throwable t) {
            failed = true;
            LOGGER.warn("Shield Status GUI shields will redraw every frame: its render state could not be read", t);
            return null;
        }
    }

    private static void init() throws Throwable {
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();
        Class<?> mod = Class.forName("walksy.shieldstatus.ShieldStatus");
        modEnabled = lookup.unreflectGetter(Class.forName("walksy.shieldstatus.config.ShieldStatusConfig").getField("modEnabled"));
        Class<?> configState = Class.forName("walksy.shieldstatus.render.ShieldSpecialConfigState");
        checkDisplayContext = lookup.findStatic(mod, "checkDisplayContext", MethodType.methodType(void.class, ItemDisplayContext.class));
        extract = lookup.findVirtual(configState, "extractConfigState", MethodType.methodType(void.class));
        tintedColor = lookup.unreflectGetter(configState.getField("tintedColor"));
        shieldSheet = lookup.unreflectGetter(configState.getField("shieldSheet"));
        banner = lookup.unreflectGetter(configState.getField("banner"));
        rgb = lookup.findVirtual(configState.getField("tintedColor").getType(), "getRGB", MethodType.methodType(int.class));
        state = configState.getConstructor().newInstance();
    }
}
//?}
