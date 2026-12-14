//~ identifier
package org.polyfrost.polydium.compat;

import net.minecraft.client.Minecraft;
//? if < 26.4
//import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class NuitSkyTextures {
    private static final long BUDGET_BYTES = Math.max(0L, Long.getLong("polydium.nuitTextureBudgetMb", 512L)) * 1024L * 1024L;
    private static final long EVICTION_DELAY_TICKS = 200L;
    private static final long EVICTION_SCAN_INTERVAL_TICKS = 20L;
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private static final Map<Identifier, Entry> ENTRIES = new HashMap<>();
    private static long residentBytes;
    private static int unloadedCount;
    private static long currentTick;

    private NuitSkyTextures() {
    }

    public static void register(Iterable<Identifier> textures) {
        for (Identifier texture : textures) {
            Entry entry = ENTRIES.computeIfAbsent(texture, id -> {
                unloadedCount++;
                return new Entry(estimateBytes(id));
            });
            entry.references++;
            if (!entry.loaded && residentBytes + entry.bytes <= BUDGET_BYTES)
                load(texture, entry);
        }
    }

    public static void release(Iterable<Identifier> textures) {
        for (Identifier texture : textures) {
            Entry entry = ENTRIES.get(texture);
            if (entry == null || --entry.references > 0)
                continue;

            ENTRIES.remove(texture);
            if (entry.loaded)
                unload(texture, entry);
            unloadedCount--;
        }
    }

    public static boolean isTrackingUse() {
        return unloadedCount > 0 || residentBytes > BUDGET_BYTES;
    }

    public static void use(Iterable<Identifier> textures) {
        for (Identifier texture : textures)
            use(texture);
    }

    public static void use(Identifier texture) {
        Entry entry = ENTRIES.get(texture);
        if (entry == null)
            return;

        entry.lastUsedTick = currentTick;
        if (!entry.loaded)
            load(texture, entry);
    }

    public static void tick() {
        currentTick++;
        if (residentBytes <= BUDGET_BYTES || currentTick % EVICTION_SCAN_INTERVAL_TICKS != 0)
            return;

        List<Map.Entry<Identifier, Entry>> candidates = new ArrayList<>();
        for (Map.Entry<Identifier, Entry> mapEntry : ENTRIES.entrySet()) {
            Entry entry = mapEntry.getValue();
            if (entry.loaded && currentTick - entry.lastUsedTick > EVICTION_DELAY_TICKS)
                candidates.add(mapEntry);
        }

        candidates.sort(Comparator.comparingLong(mapEntry -> mapEntry.getValue().lastUsedTick));
        for (Map.Entry<Identifier, Entry> candidate : candidates) {
            if (residentBytes <= BUDGET_BYTES)
                break;
            unload(candidate.getKey(), candidate.getValue());
        }
    }

    private static void load(Identifier texture, Entry entry) {
        //? if >= 26.4 {
        Minecraft.getInstance().getTextureManager().getTexture(texture);
        //?} else if >= 1.21.11 {
        /*Minecraft.getInstance().getTextureManager().registerAndLoad(texture, new SimpleTexture(texture));
        *///?} else
        //Minecraft.getInstance().getTextureManager().register(texture, new SimpleTexture(texture));
        entry.loaded = true;
        unloadedCount--;
        entry.lastUsedTick = currentTick;
        residentBytes += entry.bytes;
    }

    private static void unload(Identifier texture, Entry entry) {
        if (!entry.loaded)
            return;

        Minecraft.getInstance().getTextureManager().release(texture);
        entry.loaded = false;
        unloadedCount++;
        residentBytes -= entry.bytes;
    }

    private static long estimateBytes(Identifier texture) {
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty())
            return 0L;

        try (InputStream in = resource.get().open()) {
            byte[] header = in.readNBytes(24);
            if (header.length < 24)
                return 0L;
            for (int i = 0; i < PNG_SIGNATURE.length; i++) {
                if (header[i] != PNG_SIGNATURE[i])
                    return 0L;
            }
            return (readInt(header, 16) & 0xFFFFFFFFL) * (readInt(header, 20) & 0xFFFFFFFFL) * 4L;
        } catch (IOException e) {
            return 0L;
        }
    }

    private static int readInt(byte[] bytes, int offset) {
        return (bytes[offset] & 0xFF) << 24 | (bytes[offset + 1] & 0xFF) << 16 | (bytes[offset + 2] & 0xFF) << 8 | bytes[offset + 3] & 0xFF;
    }

    private static final class Entry {
        private final long bytes;
        private int references;
        private boolean loaded;
        private long lastUsedTick;

        private Entry(long bytes) {
            this.bytes = bytes;
        }
    }
}
