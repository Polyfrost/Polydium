package org.polyfrost.polydium.client;

import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

public class PolydiumToggles {
    //? if >= 1.21.10
    @Switch(title = "Faster Sky", description = "Skips drawing sky that is hidden behind blocks.")
    public static boolean deferredSky = true;
    //? if >= 1.21.8
    @Switch(title = "Faster Animated Items in Menus", description = "Redraws moving items in menus only when they change.")
    public static boolean guiItemBake = true;
    @Switch(title = "Skip Hidden Particles", description = "Skips particles in parts of the world you cannot see.")
    public static boolean particleSectionCull = true;
    @Switch(title = "Bigger Chunk Cache", description = "Builds chunks faster. Uses more memory.")
    public static boolean sectionCacheSize = true;
    //? if >= 1.21.10
    @Switch(title = "Faster F3 Screen", description = "Updates the F3 screen a few times per second instead of every frame.")
    public static boolean debugEntryCache = true;
    @Switch(title = "Fewer Sound Updates", description = "Only updates where sounds come from when you move or turn.")
    public static boolean soundListenerThrottle = true;
    //? if < 26.1
    //@Switch(title = "Better FPS Limit", description = "Keeps FPS closer to the FPS limit, like newer Minecraft versions.")
    public static boolean preciseFrameLimiter = true;
    //? if >= 1.21.10
    @Switch(title = "Skip World Loading Delay", description = "Closes the world loading screen as soon as the world is ready.")
    public static boolean hideLevelLoadingScreen = true;
    @Switch(title = "Hide Reload Overlay", description = "Keeps showing the game while resource packs reload, instead of the loading screen.")
    public static boolean hideReloadOverlay = true;
    @Switch(title = "Hide Title Fade", description = "Shows the title screen right away, without fading in.")
    public static boolean hideTitleFade = true;
    @Switch(title = "Free Texture Memory", description = "Uses less memory for block textures. Applies after resource packs reload.")
    public static boolean spriteMipRelease = true;
    @Switch(title = "Faster Underlined Text", description = "Draws underlined and crossed-out text faster.")
    public static boolean textEffectMerge = true;
    //? if < 26.1
    //@Switch(title = "Faster Solid Items", description = "Draws items with no see-through parts faster, like newer Minecraft versions.")
    public static boolean opaqueItemCutout = false;
    //? if < 1.21.4
    //@Switch(title = "Faster Text Shadows", description = "Draws text shadows together with the text, like newer Minecraft versions.")
    public static boolean singlePassTextShadow = true;
    //? if >= 26.3
    @Switch(title = "Faster Sky on Vulkan", description = "Draws the sky with less work on Vulkan.")
    public static boolean skyMainPass = true;
    //? if >= 26.3
    @Switch(title = "Faster Borderless (Experimental)", description = "Windows only. Can raise FPS in borderless fullscreen. G-Sync and FreeSync will not work. Turn off if alt-tab shows a black screen. Applies the next time you go fullscreen.")
    public static boolean experimentalBorderless = false;
    //? if >= 1.21.8
    @Switch(title = "Skip Hidden Chunks", description = "Skips parts of the world hidden behind closer blocks when your graphics card is slowing the game down.")
    public static boolean occlusionCulling = true;
    public static boolean skipItemQuadStack = true;
    @Switch(title = "Faster Glowing Outlines", description = "Draws glowing outlines only on the part of the screen where they appear.")
    public static boolean outlineScissor = true;
    @Switch(title = "Skip Idle Chests and Spawners", description = "Skips updates for closed chests, and for spawners with no player nearby.")
    public static boolean idleBlockEntityTicks = true;
    //? if >= 1.21.11
    @Switch(title = "Faster Frame Start (Vulkan)", description = "With vsync off on Vulkan, starts the next frame sooner.")
    public static boolean earlyAcquire = true;
    //? if >= 1.21.11 && < 26.2
    //@Slider(title = "Frames Ahead (Vulkan)", description = "How many frames are prepared ahead on Vulkan. Higher can raise FPS but adds input delay. Applies after restarting the game.", min = 2, max = 4, step = 1)
    public static int framesInFlight = 2;
    @Switch(title = "Faster Dynamic Lights", description = "Speeds up LambDynamicLights when chunks are built.")
    public static boolean dynamicLightOptimisticRead = true;
    @Switch(title = "Spread Light Updates", description = "Spreads ScalableLux light updates over a few frames to reduce stutter.")
    public static boolean clientLightBudget = true;
    @Switch(title = "Fewer Chunk Rebuilds", description = "Stops ScalableLux from rebuilding newly loaded chunks more than once.")
    public static boolean chunkLoadDirtyOnce = true;
    @Switch(title = "Faster Particle Lighting", description = "Speeds up light lookups for Particle Core particles.")
    public static boolean particleLightCacheRead = true;
    //? if >= 1.21.10
    @Switch(title = "Background Particle Updates", description = "Updates Particle Core particles while the rest of the frame is drawn.")
    public static boolean particleTickOverlap = true;
    @Switch(title = "Faster Entity Data", description = "Reads entity names and other entity data faster.")
    public static boolean syncedDataCopies = true;
    @Switch(title = "Faster Startup", description = "Uses all CPU cores to prepare block data at startup.")
    public static boolean parallelBlockStateCache = true;
    @Switch(title = "Faster Title Screen", description = "Shows the title screen without waiting for your account profile to load.")
    public static boolean initialScreensProfile = true;
    //? if >= 1.21.11
    @Switch(title = "Faster Animated Textures", description = "Updates animated textures with less work. Applies after resource packs reload.")
    public static boolean animatedSpriteOrder = true;
    //? if >= 26.2
    @Switch(title = "Faster Terrain", description = "With Sodium, draws closer block faces first so fewer hidden ones are drawn. Applies to chunks built after the change.")
    public static boolean nearestPlaneQuadOrder = true;
    //? if >= 26.2
    @Switch(title = "Background Upload (Vulkan)", description = "On Vulkan, sends entities, text, items and particles to the graphics card in the background.")
    public static boolean backgroundVertexCopy = true;
    @Switch(title = "Faster Xaero's Minimap", description = "Redraws Xaero's Minimap at most 60 times per second, or 20 while the camera is still.")
    public static boolean xaeroMinimapHudCache = true;
    @Switch(title = "Faster Xaero's Radar Icons", description = "Remembers each entity's radar icon for a second instead of looking it up on every redraw.")
    public static boolean xaeroRadarIconCache = true;
    @Switch(title = "Faster Xaero's World Map", description = "Checks the map for changes every 8 frames instead of every frame.")
    public static boolean xaeroWorldMapRegionThrottle = true;
}
