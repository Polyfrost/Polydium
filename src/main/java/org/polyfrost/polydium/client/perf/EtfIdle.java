package org.polyfrost.polydium.client.perf;

//? if >= 1.21.10 {
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.pig.Pig;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.compat.Mods;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Leaves vanilla mobs without an ETF/EMF state while no loaded resource and no setting can give them a variant, a glowing texture or a
 * custom model. ETF and EMF then treat them like anything else they don't track.
 */
public final class EtfIdle {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");
    private static final String ETF = "traben.entity_texture_features.";
    private static final String EMF = "traben.entity_model_features.";
    private static final byte ELIGIBLE = 1, NOT_ELIGIBLE = 2;

    /** Everything read from ETF and EMF, or null when one of them isn't as expected. */
    // With assertions on, ETF throws for a render state it gave nothing.
    private static final Access ACCESS = Mods.loaded("entity_texture_features") && !EntityRenderState.class.desiredAssertionStatus() ? Access.open() : null;
    // Constants, so the JIT can inline the calls made for each mob
    private static final Object NULL_STATE = ACCESS == null ? null : ACCESS.nullState;
    private static final MethodHandle STATE_GETTER = ACCESS == null ? null : ACCESS.stateGetter;
    private static final MethodHandle STATE_SETTER = ACCESS == null ? null : ACCESS.stateSetter;

    private static Scan scan;
    private static boolean idle;
    private static boolean stripRuns;
    private static boolean loggedOn;
    private static boolean loggedOff;

    private EtfIdle() {
    }

    /** Once per entity extraction pass, on the render thread. */
    static void begin() {
        if (ACCESS == null)
            return;
        Minecraft minecraft = Minecraft.getInstance();
        // While resources load, the old ETF and EMF caches can already meet new models and textures
        if (!PolydiumToggles.etfIdle || /*? if >= 26.2 {*/minecraft.gui.overlay()/*?} else {*//*minecraft.getOverlay()*//*?}*/ != null) {
            idle = false;
            return;
        }
        String reason;
        try {
            // ETF makes a new manager after every resource reload, settings change and disconnect
            Object manager = ACCESS.manager.invokeExact();
            if (scan == null || scan.manager != manager)
                scan = Scan.start(manager, minecraft.getResourceManager());
            if (!scan.done) {
                idle = false;
                return;
            }
            reason = scan.reason != null ? scan.reason : ACCESS.settingsReason();
        } catch (Throwable e) {
            reason = e.toString();
        }
        idle = reason == null;
        if (!idle && !loggedOff) {
            loggedOff = true;
            LOGGER.info("Not skipping ETF and EMF work for mobs: {}", reason);
        }
    }

    /** Whether ETF should get no state for this entity. Only asked while its render state is being extracted in the level pass. */
    static boolean skips(Entity entity, EntityStateReuse.Holder holder) {
        // stripRuns: the placeholder must never be left in a render state
        if (!idle || !stripRuns)
            return false;
        byte kind = holder.polydium$etfIdleKind();
        if (kind == 0) {
            kind = eligible(entity.getClass()) ? ELIGIBLE : NOT_ELIGIBLE;
            holder.polydium$setEtfIdleKind(kind);
        }
        if (kind != ELIGIBLE)
            return false;
        if (!loggedOn) {
            loggedOn = true;
            LOGGER.info("Skipping ETF and EMF work for mobs no pack changes");
        }
        return true;
    }

    static boolean eligible(Class<?> type) {
        // Players have skin features; mooshroom mushrooms and EMF's warm chicken and pig models read the state themselves
        return type.getName().startsWith("net.minecraft.") && LivingEntity.class.isAssignableFrom(type) && !Avatar.class.isAssignableFrom(type)
            && !MushroomCow.class.isAssignableFrom(type) && !Chicken.class.isAssignableFrom(type) && !Pig.class.isAssignableFrom(type);
    }

    /** What ETF is given instead of a new state; {@link #strip} takes it out again. */
    static Object placeholder() {
        return NULL_STATE;
    }

    /** After all of a render state's extraction, ETF's included. */
    public static void strip(EntityRenderState state) {
        if (STATE_GETTER == null)
            return;
        stripRuns = true;
        try {
            if ((Object) STATE_GETTER.invokeExact(state) == NULL_STATE)
                STATE_SETTER.invokeExact(state, (Object) null);
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    /** Whether mounting nothing on ETF's empty stack, and taking it off again, can be left out: both change nothing ETF reads. */
    public static boolean skipsEmptyMount() {
        return idle && PolydiumToggles.etfIdle && RenderSystem.isOnRenderThread();
    }

    private static final class Scan {
        final Object manager;
        String reason;
        volatile boolean done;

        private Scan(Object manager) {
            this.manager = manager;
        }

        static Scan start(Object manager, ResourceManager resources) {
            Scan scan = new Scan(manager);
            CompletableFuture.runAsync(() -> {
                String reason;
                try {
                    reason = resourceReason(resources);
                } catch (Throwable e) {
                    reason = "could not list resources: " + e;
                }
                scan.reason = reason;
                scan.done = true;
            });
            return scan;
        }
    }

    private static String resourceReason(ResourceManager manager) {
        Set<String> ids = new HashSet<>();
        for (String directory : new String[]{"optifine", "etf", "emf", "textures"})
            for (Identifier id : manager.listResources(directory, id -> true).keySet())
                ids.add(id.toString());
        return resourceReason(ids);
    }

    /** The first resource that lets ETF or EMF change a mob, given all "namespace:path" ids under optifine, etf, emf and textures; null if none. */
    static String resourceReason(Collection<String> all) {
        Set<String> ids = all instanceof Set<String> set ? set : new HashSet<>(all);
        for (String id : ids)
            if (changesMobs(id, ids))
                return "found " + id;
        return null;
    }

    private static boolean changesMobs(String id, Set<String> ids) {
        String path = id.substring(id.indexOf(':') + 1);
        if (!path.startsWith("textures/"))
            // Skies, connected textures and colour maps belong to other mods; anything else there may be for ETF or EMF
            return !path.startsWith("optifine/sky/") && !path.startsWith("optifine/ctm/") && !path.startsWith("optifine/colormap/");
        if (path.endsWith(".properties"))
            return true;
        // Particles (sga_e.png, explosion_12.png) and menus (the downloaded realms:textures/gui/images/12.png) are on no mob
        if (!path.endsWith(".png") || path.startsWith("textures/particle/") || path.startsWith("textures/gui/"))
            return false;
        if (path.endsWith("_e.png") || path.endsWith("_blink.png") || path.endsWith("_blink2.png") || path.endsWith("_enchant.png"))
            return true;
        // Vanilla's debug2.png and aztec2.png are no variants
        if (!path.endsWith("2.png") || path.startsWith("textures/block/") || path.startsWith("textures/painting/"))
            return false;
        // cow2.png is a variant of cow.png, and wolf1.2.png one of wolf1.png
        String base = id.substring(0, id.length() - "2.png".length());
        return ids.contains(base + ".png") || base.endsWith(".") && ids.contains(base + "png");
    }

    private record Setting(String name, MethodHandle getter, Object expected) {
    }

    private static final class Access {
        final Object nullState;
        final MethodHandle stateGetter;
        final MethodHandle stateSetter;
        final MethodHandle manager;
        final MethodHandle etfConfig;
        final MethodHandle emfConfig;
        final Setting[] etfSettings;
        final Setting[] emfSettings;

        private Access() throws ReflectiveOperationException {
            MethodHandles.Lookup lookup = MethodHandles.lookup();
            Class<?> state = find(ETF + "features.state.ETFEntityRenderState");
            nullState = state.getField("NULL").get(null);
            Field holder = null;
            for (Field field : EntityRenderState.class.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType() != state)
                    continue;
                if (holder != null)
                    throw new NoSuchFieldException("more than one ETF state in EntityRenderState");
                holder = field;
            }
            if (nullState == null || holder == null)
                throw new NoSuchFieldException("no ETF state in EntityRenderState");
            MethodHandles.Lookup own = MethodHandles.privateLookupIn(EntityRenderState.class, lookup);
            stateGetter = own.unreflectGetter(holder).asType(MethodType.methodType(Object.class, EntityRenderState.class));
            stateSetter = own.unreflectSetter(holder).asType(MethodType.methodType(void.class, EntityRenderState.class, Object.class));
            manager = lookup.unreflect(find(ETF + "features.ETFManager").getMethod("getInstance")).asType(MethodType.methodType(Object.class));

            etfConfig = config(lookup, ETF + "ETF");
            Class<?> etf = find(ETF + "config.ETFConfig");
            etfSettings = settings(lookup, etf, "debugLoggingMode", "None", "stackDebugPrinting", false, "entityRandomOverrides", Map.of(),
                "entityEmissiveOverrides", Map.of(), "entityEmissiveBrightOverrides", Map.of(), "entityRenderLayerOverrides", Map.of(),
                "entityLightOverrides", Map.of());
            if (Mods.loaded("entity_model_features")) {
                emfConfig = config(lookup, EMF + "EMF");
                emfSettings = settings(lookup, find(EMF + "config.EMFConfig"), "renderModeChoice", "NORMAL", "entityRenderModeOverrides", Map.of(),
                    "debugOnRightClick", false);
            } else {
                emfConfig = null;
                emfSettings = new Setting[0];
            }
        }

        static Access open() {
            try {
                return new Access();
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                LOGGER.info("Not skipping ETF and EMF work for mobs: {}", e.toString());
                return null;
            }
        }

        private static Class<?> find(String name) throws ClassNotFoundException {
            return Class.forName(name, false, EtfIdle.class.getClassLoader());
        }

        private static MethodHandle config(MethodHandles.Lookup lookup, String main) throws ReflectiveOperationException {
            MethodHandle handler = lookup.unreflect(find(main).getMethod("config"));
            MethodHandle config = lookup.unreflect(handler.type().returnType().getMethod("getConfig"));
            return MethodHandles.filterReturnValue(handler, config).asType(MethodType.methodType(Object.class));
        }

        private static Setting[] settings(MethodHandles.Lookup lookup, Class<?> config, Object... namesAndExpected) throws ReflectiveOperationException {
            List<Setting> settings = new ArrayList<>();
            for (int i = 0; i < namesAndExpected.length; i += 2) {
                String name = (String) namesAndExpected[i];
                settings.add(new Setting(name, lookup.unreflectGetter(config.getField(name)).asType(MethodType.methodType(Object.class, Object.class)), namesAndExpected[i + 1]));
            }
            return settings.toArray(Setting[]::new);
        }

        String settingsReason() throws Throwable {
            String reason = settingsReason("ETF", (Object) etfConfig.invokeExact(), etfSettings);
            return reason != null || emfConfig == null ? reason : settingsReason("EMF", (Object) emfConfig.invokeExact(), emfSettings);
        }

        private static String settingsReason(String mod, Object config, Setting[] settings) throws Throwable {
            for (Setting setting : settings)
                if (!harmless((Object) setting.getter.invokeExact(config), setting.expected))
                    return mod + " setting " + setting.name;
            return null;
        }
    }

    /** Whether a setting has the value with which ETF and EMF do nothing of their own; an enum is given by its constant's name. */
    static boolean harmless(Object value, Object expected) {
        if (value instanceof Map<?, ?> map)
            return map.isEmpty();
        return expected.equals(value instanceof Enum<?> constant ? constant.name() : value);
    }
}
//?}
