package org.polyfrost.polydium.client;

import org.polyfrost.oneconfig.api.config.v1.annotations.Slider;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

public class PolydiumToggles {
    //? if >= 1.21.10
    @Switch(title = "Deferred Sky", description = "Draws the sky after terrain so hidden sky pixels are skipped.")
    public static boolean deferredSky = true;
    //? if >= 1.21.8
    @Switch(title = "GUI Item Baking", description = "Redraws animated GUI items only when their animation actually moves.")
    public static boolean guiItemBake = true;
    //? if >= 1.21.8
    @Switch(title = "GUI Item Glint Overlay", description = "Keeps enchanted GUI items cached, instead of redrawing them every frame. Needs GUI Item Baking.")
    public static boolean guiItemGlint = true;
    @Switch(title = "Particle Section Culling", description = "Skips particles in chunk sections Sodium has culled.")
    public static boolean particleSectionCull = true;
    @Switch(title = "Larger Section Copy Cache", description = "Keeps more copied chunk sections for meshing. Uses more memory.")
    public static boolean sectionCacheSize = true;
    //? if >= 1.21.10
    @Switch(title = "Debug Entry Cache", description = "Refreshes F3 debug entries on an interval instead of every frame.")
    public static boolean debugEntryCache = true;
    @Switch(title = "Sound Listener Throttle", description = "Stops sending unchanged listener position updates to the sound thread.")
    public static boolean soundListenerThrottle = true;
    //? if < 26.1
    //@Switch(title = "Precise Frame Limiter", description = "Replaces the vanilla FPS limiter with a more accurate one implemented in MC 26.1+.")
    public static boolean preciseFrameLimiter = true;
    //? if >= 1.21.10
    @Switch(title = "Skip Level Loading Delay", description = "Closes the level loading screen as soon as the world is ready instead of waiting an extra half second on new worlds.")
    public static boolean hideLevelLoadingScreen = true;
    @Switch(title = "Hide Reload Overlay")
    public static boolean hideReloadOverlay = true;
    @Switch(title = "Hide Title Fade")
    public static boolean hideTitleFade = true;
    @Switch(title = "Free Sprite Mipmaps", description = "Frees generated sprite mipmaps from the CPU once atlas is uploaded. Applies on next resource reload.")
    public static boolean spriteMipRelease = true;
    @Switch(title = "Merge Text Decorations", description = "Draws each underlined or strikethrough run of text as one quad instead of one per character.")
    public static boolean textEffectMerge = true;
    //? if < 26.1
    //@Switch(title = "Cutout Opaque Items", description = "Draws items whose textures have no semi-transparent pixels without blending, as MC 26.1+ does.")
    public static boolean opaqueItemCutout = false;
    //? if < 1.21.4
    //@Switch(title = "Single-Pass Text Shadows", description = "Draws text shadows in the same pass as the text, as MC 1.21.4+ does.")
    public static boolean singlePassTextShadow = true;
    //? if >= 26.3
    @Switch(title = "Sky In Main Pass", description = "On Vulkan, draws the deferred sky inside the main render pass instead of closing and reopening it.")
    public static boolean skyMainPass = true;
    //? if >= 1.21.11
    @Switch(title = "Capture-Friendly Borderless", description = "On Windows with Vulkan and Cubes Without Borders, stops the driver from turning Borderless into exclusive fullscreen so Discord and other screen capture keep working. Turn on if your stream freezes in Borderless. Can add latency and can cost a lot of FPS on some GPUs (about 20% on an AMD integrated GPU). On OpenGL, use Compatibility Borderless instead.")
    public static boolean captureFriendlyBorderless = false;
    //? if >= 1.21.8
    @Switch(title = "Occlusion Culling", description = "Skips chunk sections hidden behind nearer terrain when the GPU is the bottleneck.")
    public static boolean occlusionCulling = true;
    public static boolean skipItemQuadStack = true;
    @Switch(title = "Entity Outline Scissor", description = "Runs the glowing outline post passes only over the screen area the outlines can reach.")
    public static boolean outlineScissor = true;
    //? if >= 1.21.11
    @Switch(title = "Skip Invisible Vignette", description = "Skips drawing the screen-edge vignette while it is fully black and changes nothing, which it is after about half a minute in full light.")
    public static boolean vignetteSkip = true;
    @Switch(title = "Deferred Ambient Block Effects", description = "Runs the client tick's search for ambient block particles and sounds two frames later, so the frame that ran the tick is shorter.")
    public static boolean animateTickDefer = true;
    @Switch(title = "Skip Off-Screen Sun And Moon", description = "On OpenGL with an NVIDIA GPU, skips drawing the sun or the moon while it is entirely outside the view.")
    public static boolean sunMoonCull = true;
    @Switch(title = "Idle Block Entity Ticks", description = "Skips client ticks of chests with resting lids and of spawners with no player nearby.")
    public static boolean idleBlockEntityTicks = true;
    //? if >= 1.21.11
    @Switch(title = "Early Swapchain Acquire", description = "With vsync off on Vulkan, takes the next screen image right after the GPU wait instead of after the client tick.")
    public static boolean earlyAcquire = true;
    //? if >= 1.21.11 && < 26.2
    //@Slider(title = "Vulkan Frames In Flight", description = "How many frames the CPU may queue ahead of the GPU on Vulkan. Higher can raise FPS at the cost of input latency. Applies after restarting the game.", min = 2, max = 4, step = 1)
    public static int framesInFlight = 2;
    @Switch(title = "Lock-free Dynamic Light Reads", description = "Lets chunk meshing read LambDynamicLights' light sources without taking its shared lock for every block, falling back to the lock only when the sources changed during the read.")
    public static boolean dynamicLightOptimisticRead = true;
    @Switch(title = "Skip Empty Dynamic Light Lookups", description = "Answers LambDynamicLights' lookups with no light right away while there is no light source anywhere.")
    public static boolean dynamicLightEmptySkip = true;
    @Switch(title = "Fast Angle Wrapping", description = "Wraps angles that are within one turn without the slow remainder vanilla uses, with exactly the same result.")
    public static boolean angleWrapFastPath = true;
    //? if >= 1.21.10
    @Switch(title = "Idle Entity Texture and Model Features", description = "Skips the work ETF and EMF do for each vanilla mob while no loaded resource pack or setting of theirs can change it.")
    public static boolean etfIdle = true;
    @Switch(title = "Spread Light Updates", description = "Spreads ScalableLux's client light updates over a few frames instead of doing a whole burst of block changes in one frame, and keeps them out of frames that also ran a game tick.")
    public static boolean clientLightBudget = true;
    @Switch(title = "Mark Loaded Chunks Dirty Once", description = "Stops ScalableLux from marking a newly loaded chunk's sections for a rebuild several times over; the chunk is still marked once, as in vanilla.")
    public static boolean chunkLoadDirtyOnce = true;
    @Switch(title = "Lock-Free Particle Light Cache", description = "Reads Particle Core's shared particle light cache without locking it, so particles at the same block on different threads no longer wait for each other's light lookup.")
    public static boolean particleLightCacheRead = true;
    //? if >= 1.21.10
    @Switch(title = "Overlapped Particle Ticking", description = "Runs Particle Core's particle tick on its own high-priority threads and lets it keep running while the frame's other rendering work starts, collecting particles for drawing only when they are submitted.")
    public static boolean particleTickOverlap = true;
    //? if >= 1.21.10
    @Switch(title = "Parallel Particle Extraction", description = "Collects large particle groups for drawing on several threads.")
    public static boolean particleParallelExtract = true;
    //? if >= 1.21.11
    @Switch(title = "Sliced Particle Extraction", description = "Hands each Parallel Particle Extraction thread its share of particles as a range of one bulk copy instead of adding them one by one.")
    public static boolean particleExtractSlices = true;
    //? if >= 1.21.11
    @Switch(title = "Overlapped Particle Extraction", description = "Lets Parallel Particle Extraction's threads keep extracting while the frame's other work goes on, joining them before the particles are submitted for drawing.")
    public static boolean particleExtractOverlap = true;
    @Switch(title = "Direct Model Part Rendering", description = "Renders an entity model's child parts directly instead of through each part's full render call.")
    public static boolean modelFastChildren = true;
    //? if >= 26.2
    @Switch(title = "Mob Model Instancing", description = "Keeps mob models on the GPU and sends one small matrix per body part each frame instead of every vertex. Mobs with translucent, glinting or custom layers are drawn as before.")
    public static boolean modelInstancing = true;
    //? if >= 26.2
    @Switch(title = "Item Meshes", description = "Keeps the models of held, dropped, framed and displayed items on the GPU and sends one small record per item each frame instead of every vertex. Translucent, glowing and custom items are drawn as before.")
    public static boolean itemMeshes = true;
    @Switch(title = "Synced Data Copies", description = "Reads entity flags, custom names and display view ranges from plain copies instead of the synced entity data table.")
    public static boolean syncedDataCopies = true;
    @Switch(title = "Parallel Block State Caches", description = "Builds the shape and light caches of all block states on all cores at startup.")
    public static boolean parallelBlockStateCache = true;
    @Switch(title = "No Profile Wait Before Title", description = "Builds the screens shown before the title screen without waiting for the session server profile.")
    public static boolean initialScreensProfile = true;
    //? if >= 1.21.11
    @Switch(title = "Animated Sprite Order", description = "Draws interpolated animated textures before frame-switching ones so each atlas pass binds each pipeline once. Applies from the next resource reload.")
    public static boolean animatedSpriteOrder = true;
    @Switch(title = "Nearest Plane Quad Order", description = "With Sodium, draws each terrain face direction's quads nearest plane first so the GPU shades fewer hidden faces. Applies to sections built after the change.")
    public static boolean nearestPlaneQuadOrder = true;
    @Switch(title = "Indirect Terrain Draws", description = "With Sodium on OpenGL, has the GPU read terrain draw commands from a buffer instead of passing each one through the driver.")
    public static boolean glIndirectTerrain = true;
    //? if >= 1.21.11
    @Switch(title = "Skip Unused Distant Terrain Sample", description = "With Sodium and RGSS texture filtering, skips a texture sample on distant terrain that has no effect on the result.")
    public static boolean rgssFarSkip = true;
    //? if >= 1.21.11
    @Switch(title = "Cached Present Framebuffer", description = "On OpenGL with an NVIDIA GPU, shows each frame from a framebuffer kept for that purpose instead of setting up a shared one again every frame.")
    public static boolean glPresentCachedFbo = true;
    //? if >= 1.21.11
    @Switch(title = "Single-Call Framebuffer Switches", description = "On OpenGL with an NVIDIA GPU, switches the read and draw framebuffers with one driver call instead of two when both change.")
    public static boolean glCombinedFramebufferBind = true;
    //? if >= 26.3
    @Switch(title = "NVIDIA Persistent Buffers", description = "On OpenGL with an NVIDIA GPU, keeps the persistently mapped buffers vanilla turns off there, so per-draw data is written straight into GPU memory. Off by default: vanilla turned it off there for lag spikes (MC-307596). Applies after restarting the game.")
    public static boolean glNvidiaBufferStorage = false;
    //? if >= 1.21.11
    @Switch(title = "Fewer Framebuffer Switches", description = "On OpenGL, stops clears and screenshots switching back to the screen's framebuffer when they finish; the next pass switches to its own anyway.")
    public static boolean glLazyFramebufferUnbind = true;
    //? if >= 1.21.11
    @Switch(title = "Depth Clears On Pass Framebuffer", description = "On OpenGL with an NVIDIA GPU, clears the depth buffer before the hand and the GUI in the framebuffer the world was drawn to instead of setting up a shared one each time.")
    public static boolean glPassDepthClear = true;
    //? if >= 26.2
    @Switch(title = "Background Vertex Copy", description = "On Vulkan, copies the world's entity, text, item and particle vertices into GPU memory on a separate thread while terrain is prepared.")
    public static boolean backgroundVertexCopy = true;
    @Switch(title = "Xaero's Minimap HUD Caching", description = "Caches Xaero's Minimap and redraws it at most 60 times per second, or 20 while the camera is still.")
    public static boolean xaeroMinimapHudCache = true;
    @Switch(title = "Xaero's Radar Icon Caching", description = "Remembers each entity's radar icon for a second instead of looking it up on every minimap redraw.")
    public static boolean xaeroRadarIconCache = true;
    @Switch(title = "Xaero's World Map Region Throttling", description = "Checks map regions with nothing to upload every 8 frames instead of every frame.")
    public static boolean xaeroWorldMapRegionThrottle = true;
}
