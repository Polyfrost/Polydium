package org.polyfrost.polydium.compat;

@SuppressWarnings("PreferKotlin") // the mixin config plugin calls applies() while Mixin is still being set up
public final class ImGuiArm64Natives {
    private static final String DIR = "polydium/natives/windows-arm64/";

    private ImGuiArm64Natives() {
    }

    public static boolean applies() {
        return System.getProperty("os.name", "").startsWith("Windows") && "aarch64".equals(System.getProperty("os.arch"));
    }

    public static String resource(String path) {
        String candidate = DIR + path.substring(path.lastIndexOf('/') + 1);
        return ImGuiArm64Natives.class.getClassLoader().getResource(candidate) != null ? candidate : path;
    }
}
