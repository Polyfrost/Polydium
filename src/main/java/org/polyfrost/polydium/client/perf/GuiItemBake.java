package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 {
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
//? if >= 26.1
import net.minecraft.client.gui.render.DynamicAtlasAllocator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.util.Util;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;

public final class GuiItemBake {
    public static final int SPRITE = 1;
    /** Foil left out of the slot and drawn on top by {@link GuiItemGlint}. */
    public static final int GLINT = 2;
    public static final int FOIL = 4;
    private static final long GLINT_STEP = 60L;
    private static final boolean GLINT_MIXINS = !PolydiumMixinPlugin.isDisabled("GuiItemGlint");

    public static long textureTick;
    private static long glintFrame;
    private static double glintStrength = Double.NaN;
    private static long glintEpoch;

    private static boolean preparing;

    private GuiItemBake() {
    }

    public interface Access {
        void polydium$bake(int reason);

        int polydium$baked();

        void polydium$setGlintSprite(TextureAtlasSprite sprite);

        TextureAtlasSprite polydium$glintSprite();
    }

    public interface Slot {
        long polydium$stamp();

        void polydium$setStamp(long stamp);
    }

    public static void begin() {
        preparing = true;
        Options options = Minecraft.getInstance().options;
        double strength = options.glintStrength().get();
        if (strength != glintStrength) {
            glintStrength = strength;
            glintEpoch++;
        }
        glintFrame = (long) (Util.getMillis() * options.glintSpeed().get() * 8.0) / GLINT_STEP + glintEpoch;
    }

    public static void end() {
        preparing = false;
        GuiItemGlint.clear();
    }

    public static boolean glint(ItemStackRenderState.FoilType type) {
        return GLINT_MIXINS && PolydiumToggles.guiItemGlint && type == ItemStackRenderState.FoilType.STANDARD;
    }

    public static boolean animated(ItemStackRenderState state) {
        return !preparing || state.isOversizedInGui() || !(state instanceof TrackingItemStackRenderState);
    }

    public static boolean glintOverlay(ItemStackRenderState state) {
        return preparing && (((Access) state).polydium$baked() & (GLINT | FOIL)) == GLINT && !state.isAnimated();
    }

    /** Foil that {@link GuiItemGlint} captures into the slot's glint UVs and draws on top. */
    public static boolean foilOverlay(ItemStackRenderState state) {
        return preparing && state instanceof TrackingItemStackRenderState item && foilCaptured(item, ((Access) state).polydium$baked()) && !state.isAnimated();
    }

    private static boolean foilCaptured(TrackingItemStackRenderState item, int reasons) {
        //? if >= 1.21.11 && < 26.3 {
        /*return (reasons & FOIL) != 0 && GLINT_MIXINS && PolydiumToggles.guiItemGlint
            && PolydiumMixinPlugin.glintCaptureMixins == 3 && GuiItemGlint.capturable(item.getModelIdentity());
        *///?} else
        return false;
    }

    //? if >= 26.1 {
    public static DynamicAtlasAllocator.SlotState refresh(DynamicAtlasAllocator.SlotState state, DynamicAtlasAllocator.Slot slot, TrackingItemStackRenderState item) {
        long stamp = stamp(item);
        Slot stamped = (Slot) slot;
        if (stamp == 0L) {
            stamped.polydium$setStamp(0L);
            return state;
        }
        boolean ready = state == DynamicAtlasAllocator.SlotState.READY;
        if (ready && stamped.polydium$stamp() == stamp) {
            return state;
        }
        stamped.polydium$setStamp(stamp);
        return ready ? DynamicAtlasAllocator.SlotState.STALE : state;
    }
    //?} else {
    /*public static boolean redraw(TrackingItemStackRenderState item, Object slot) {
        if (!(slot instanceof Slot stamped)) {
            return false;
        }
        long stamp = stamp(item);
        if (stamp == 0L) {
            stamped.polydium$setStamp(0L);
            return false;
        }
        if (stamped.polydium$stamp() == stamp) {
            return false;
        }
        stamped.polydium$setStamp(stamp);
        return true;
    }

    public static Object stampNewSlot(Object slot, TrackingItemStackRenderState item) {
        if (slot instanceof Slot stamped) {
            stamped.polydium$setStamp(stamp(item));
        }
        return slot;
    }
    *///?}

    // 0 if Polydium doesn't cache this item
    private static long stamp(TrackingItemStackRenderState item) {
        if (!preparing || !(item instanceof Access access)) {
            return 0L;
        }
        int reasons = access.polydium$baked();
        if (reasons == 0 || item.isAnimated()) {
            return 0L;
        }
        long time = (reasons & SPRITE) != 0 ? textureTick : 0L;
        long frame = (reasons & FOIL) != 0 && !foilCaptured(item, reasons) ? glintFrame : 0L;
        return (time + frame) << 3 | reasons;
    }
}
//?}
