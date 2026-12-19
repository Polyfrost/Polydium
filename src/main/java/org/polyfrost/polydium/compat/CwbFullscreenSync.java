package org.polyfrost.polydium.compat;

import com.mojang.blaze3d.platform.Window;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CwbFullscreenSync {
    public static final String EXCLUSIVE_KEY = "exclusiveFullscreen:";
    public static final String SYNCED_KEY = "polydiumCwbSync:";
    private static final Logger LOGGER = LogUtils.getLogger();

    private static boolean broken;
    private static Object config;
    private static Method getMode, setMode, getPreferred, setPreferred;
    private static Field windowPreferred, configFile;
    private static Object off, exclusive, borderless;
    private static Boolean startupExclusive;
    private static Boolean pendingFullscreen;

    private CwbFullscreenSync() {}

    @SuppressWarnings({"unchecked", "rawtypes"}) // the enum class is only known at runtime through reflection
    private static boolean init() {
        if (config != null) return true;
        if (broken) return false;
        try {
            Class<?> modeClass = Class.forName("dev.kirant.cwb.FullscreenMode");
            Class<?> configClass = Class.forName("dev.kirant.cwb.CWBConfig");
            config = Class.forName("dev.kirant.cwb.CWB").getField("CONFIG").get(null);
            getMode = configClass.getMethod("getFullscreenMode");
            setMode = configClass.getMethod("setFullscreenMode", modeClass);
            getPreferred = configClass.getMethod("getPreferredFullscreenMode");
            setPreferred = configClass.getMethod("setPreferredFullscreenMode", modeClass);
            windowPreferred = Window.class.getDeclaredField("preferredFullscreenMode");
            windowPreferred.setAccessible(true);
            configFile = configClass.getDeclaredField("filePath");
            configFile.setAccessible(true);
            off = Enum.valueOf((Class) modeClass, "OFF");
            exclusive = Enum.valueOf((Class) modeClass, "EXCLUSIVE");
            borderless = Enum.valueOf((Class) modeClass, "BORDERLESS");
            return true;
        } catch (Throwable t) {
            fail(t);
            return false;
        }
    }

    private static void fail(Throwable t) {
        broken = true;
        config = null;
        LOGGER.warn("Polydium could not sync fullscreen settings with Cubes Without Borders", t);
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static void applyOptions(Path optionsFile, boolean fullscreen) {
        if (!init()) return;
        try {
            Object preferred = getPreferred.invoke(config);
            Boolean optionsExclusive = readExclusive(optionsFile);
            if (optionsExclusive != null) {
                if (optionsExclusive) preferred = exclusive;
                else if (preferred == exclusive) preferred = borderless;
                setPreferred.invoke(config, preferred);
            }
            startupExclusive = preferred == exclusive;
            if (!Files.isRegularFile(optionsFile)) return;
            Object mode = fullscreen ? preferred : off;
            if (getMode.invoke(config) != mode) setMode.invoke(config, mode);
            pendingFullscreen = fullscreen;
        } catch (Throwable t) {
            fail(t);
        }
    }

    public static Boolean pendingFullscreen() {
        return pendingFullscreen;
    }

    public static void onOverlayClosed() {
        pendingFullscreen = null;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    public static Boolean exclusive() {
        if (!init()) return null;
        Window window = Minecraft.getInstance() != null ? Minecraft.getInstance().getWindow() : null;
        if (window == null) return startupExclusive;
        try {
            Object preferred = windowPreferred.get(window);
            if (preferred == null) preferred = getPreferred.invoke(config);
            return preferred == exclusive;
        } catch (Throwable t) {
            fail(t);
            return null;
        }
    }

    private static boolean cwbConfigSaved() throws IllegalAccessException {
        String path = (String) configFile.get(config);
        return path != null && Files.isRegularFile(Path.of(path));
    }

    private static Boolean readExclusive(Path optionsFile) throws IOException, IllegalAccessException {
        if (!Files.isRegularFile(optionsFile)) return null;
        Boolean value = null;
        boolean synced = false;
        for (String line : Files.readAllLines(optionsFile, StandardCharsets.UTF_8)) {
            if (line.startsWith(EXCLUSIVE_KEY)) value = "true".equals(line.substring(EXCLUSIVE_KEY.length()).trim());
            else if (line.startsWith(SYNCED_KEY)) synced = true;
        }
        return (synced || !cwbConfigSaved()) ? value : null;
    }
}
