package org.polyfrost.polydium.client.perf;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.Arrays;
import java.util.Map;

/**
 * Detail Armor Bar's enchantment totals, keyed by the identity of each stack's enchantment component. The component is
 * immutable, so any enchantment change replaces it and misses here. Render thread only.
 */
public final class DetailArmorBarEnchantments {
    // Four armor pieces looked up alone, all four together, and room for a swap
    static final int SLOTS = 8;
    private static final int MAX_STACKS = 8;

    private static final Object[] WANTED = new Object[MAX_STACKS];
    private static final Object[][] KEYS = new Object[SLOTS][];
    private static final Map<?, ?>[] TOTALS = new Map<?, ?>[SLOTS];
    private static int next;

    private DetailArmorBarEnchantments() {
    }

    /** Fills the wanted key from the stacks and returns its length, or -1 when there are too many to cache. */
    public static int readKey(Iterable<ItemStack> equipment) {
        int count = 0;
        for (ItemStack stack : equipment) {
            if (count == MAX_STACKS) return -1;
            WANTED[count++] = stack.isEmpty() ? ItemEnchantments.EMPTY : EnchantmentHelper.getEnchantmentsForCrafting(stack);
        }
        return count;
    }

    static int readKey(Object... components) {
        System.arraycopy(components, 0, WANTED, 0, components.length);
        return components.length;
    }

    public static Map<?, ?> find(int count) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (matches(KEYS[slot], count)) return TOTALS[slot];
        }
        return null;
    }

    public static void store(int count, Map<?, ?> totals) {
        KEYS[next] = Arrays.copyOf(WANTED, count);
        TOTALS[next] = totals;
        next = (next + 1) % SLOTS;
    }

    private static boolean matches(Object[] key, int count) {
        if (key == null || key.length != count) return false;
        for (int i = 0; i < count; i++) {
            if (key[i] != WANTED[i]) return false;
        }
        return true;
    }
}
