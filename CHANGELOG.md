## Unreleased
- Faster rendering of many mobs on Minecraft 26.2 and newer: their models stay on the GPU, and only one small matrix per body part is sent each frame
- Improved FPS on macOS with OpenGL when GLA is installed
- Fixed invisible text and player names with resource packs that have outdated core shaders on Minecraft 1.21.11, 26.1 and 26.2
- Faster distant terrain on the GPU with Sodium and RGSS texture filtering on Minecraft 1.21.11 and newer
- The vignette is no longer drawn while it is fully black and changes nothing, on Minecraft 1.21.11 and newer
- Faster rendering with many mobs, most of all with Entity Texture Features or Entity Model Features installed and no resource pack that uses them
- Faster rendering with thousands of particles on screen on Minecraft 1.21.11 and newer
- Fixed a crash on startup when Fabric API's Indigo config file is corrupted: it is reset, and a copy of the broken file is kept next to it
- Fixed a crash when joining a world with Immersive Portals and Sodium installed, on OpenGL
- Fixed a crash on Vulkan on Minecraft 1.21.11 and newer when a mod adds a chat message from another thread, such as Simple Voice Chat when it can't open a microphone
- Fixed a crash with shader packs on Vulkan and mods that read the terrain draw list, such as PvPInsight, on Minecraft 1.21.11, 26.1 and 26.2
- Fixed scrambled recordings with some game capture software on OpenGL on Minecraft 1.21.11 and newer
- Fixed a crash when tabbing back into exclusive fullscreen on Vulkan on Minecraft 26.2
- Fixed the game freezing for a moment on chat messages every couple of minutes when the chat block list could not be loaded
- Fixed open screens being drawn twice after an in-game resource reload with Resource Pack Optimizer, which hid tooltips behind inventories and left OneConfig's menu blank
- Fixed no progress bar showing during resource reloads when Hide Reload Overlay is on
- Fixed a "Network Protocol Error" when joining servers such as Hypixel with the F3 TPS line on, on Minecraft 26.4 (MC-313899)
- Fixed the game crashing at Vulkan startup on Minecraft 1.21.11 and 26.1 when Windows Smart App Control blocks spirv-cross.dll; Vulkan now also works without it
- The game now falls back to OpenGL on Minecraft 1.21.11 and 26.1 when one of the other Vulkan libraries is blocked
- Fixed Crystal Glow end crystal effects not showing with Direct Model Part Rendering on
- Fixed animated textures turned off in Sodium Extra being redrawn every tick on Minecraft 1.21.11 and newer
- Stopped the Capes mod from re-reading player profiles every frame on Minecraft 1.21.11 to 26.3
- Fixed a crash with Better Night Vision when the camera has night vision and you do not, such as when opening a ReplayMod replay, on Minecraft 1.21.1 and 1.21.11
- Fixed stutters with Litematica from saving the debug HUD profile to disk when nothing changed
- Fixed Remember My Txt bringing back an old fullscreen resolution on every launch after picking "Current"
- Fixed OptiGUI resource packs drawing server chests with the villager trade texture after right clicking a villager NPC
- Fixed not being able to join singleplayer worlds with Krypton and e4mc installed together
- Fixed Hide Reload Overlay doing nothing when Remove Reloading Screen (RRLS) is installed together with PolyPlus, which turns RRLS off
- Fixed clicks and typed text reaching the screen behind PolyPlus's loading screen during a resource reload

## 1.5.0
- Added support for Iris shader packs on Vulkan on Minecraft 1.21.11, 26.1 and 26.2 (needs Iris installed)
- Added a one-time popup and a "Try Vulkan" button in the shader menu for shader users on OpenGL
- Fixed resource packs that replace the cloud shader (such as Faithless) failing to load on Vulkan on Minecraft 1.21.11
- Fixed some Flashback replays failing to open or getting stuck on the loading screen
- Fixed a freeze when leaving a Flashback replay
- Fixed the Subtract, Darken and Lighten blend modes of PolyCrosshair, PolyHitbox and OverflowParticles looking additive on Vulkan on Minecraft 1.21.11 and 26.1
- Improved performance on Vulkan with Iris installed and no shader pack on
- Fixed shader packs using deleted Vulkan objects after being turned off and on, reloaded or switched on Minecraft 1.21.11, 26.1 and 26.2
- Fixed shader packs drawing decorated pots with the entity shader on Vulkan on Minecraft 1.21.11
- Fixed the first person hand disappearing with Gnetum and no shader pack on Minecraft 26.2 and newer
- Fixed the game getting stuck on launch when TierTagger can't reach its tierlist server
- Shorter freezes when many chunks load or unload at once, such as with Bobby

## 1.4.48
- Fixed a crash on startup with Cubes Without Borders on Vulkan on Minecraft 26.4.1

## 1.4.47
- Added support for Minecraft 26.4.1
- Fixed a crash with Iris 1.12.5 when many particles are on screen, and particles showing as the wrong type to shader packs
- Fixed a crash on startup with AsyncParticles and Iris on Vulkan on Minecraft 1.21.11 and 26.1
- Fixed nearby terrain, the hand and the HUD disappearing with Distant Horizons and no shaderpack on Minecraft 1.21.1
- Fixed resource packs being removed on Vulkan when a shader uses a reserved GLSL word such as `active`, `filter` or `input` as a variable name
- Fixed a possible crash when scrolling on Minecraft 26.4
- Fixed a crash when it rains with Serene Seasons on Minecraft 1.21.1
- Fixed Iris shaders crashing on Vulkan when the system language uses non-Latin digits
- Fixed a crash with Bobby's Dynamic Multi World when several worlds merge into each other
- Fixed a Flashback crash from zero-size UI areas on Minecraft 26.2 and 26.3
- Faster entity culling with Sodium on Minecraft 26.3 and newer

## 1.4.46
- Fixed fog, stars and comets from Atmospherics drawing over terrain
- Fixed obfuscated text shaking (MC-302569)
- Improved compatibility with other mods by replacing conflict-prone mixins with safer alternatives
- Fixed some optimizations sometimes not applying depending on mod load order
- Reduced the overhead of Polydium's hooks in hot rendering paths such as entities, text, particles, and chunks
- Faster particle rendering for plain particles
- Smoother frames on ticks with animated textures, which now update in the frame after the tick
- Occlusion culling now turns itself off when it does not make frames faster
- Less render thread waiting when occlusion culling rebuilds while flying

## 1.4.45
- Fixed a crash when minimizing the game on older Intel GPUs with OpenGL on Windows
- Fixed crashes and errors in mods that use the Iris API, such as Wakes, on Vulkan with Iris installed

## 1.4.44
- Fixed Entity Texture Features random and dyed textures (such as Fresh Animations sheep) all showing as one variant
- The Default graphics API now tries Vulkan first on Minecraft 26.4 like vanilla, also on integrated GPUs (#178)
- Integrated GPUs now get OpenGL selected explicitly instead of being left on Default, so the graphics API setting shows what is used
- Reduced the freeze with Bobby when the server unloads many chunks at once
- Fixed Iris shaders rendering the world washed out on Minecraft 1.21.1 unless F3 or a highlighted inventory slot was on screen
- Dropped support for Iris versions older than 1.12 on Minecraft 26.3
- Fixed broken shaderpack lighting and shadows with Iris on Vulkan on Minecraft 26.3 (#185)
- Fixed Iris shader packs that scale a pass (such as Foxy) drawing the world in a small box in the corner on Vulkan
- Fixed the game freezing on world join with Simple Voice Chat's microphone
- Faster GUI rendering with enchanted items, shields, compasses and clocks in the inventory or hotbar
- Faster text rendering in lobbies with many nametags
- Fewer framebuffer switches on OpenGL on Minecraft 1.21.11 to 26.2

## 1.4.43
- Fixed the game sitting at 1 FPS after raising render distance, and stutter when loading chunks, on Intel GPUs with Mesa (Linux) OpenGL
- Added support for Iris on Minecraft 26.4
- Fixed stale overlapping GUI item icons, a crash on Intel and missing shaderpack shadows on RADV with Iris on Vulkan
- Fixed a Vulkan crash while typing commands
- Fixed a crash after Save and Quit on Minecraft 26.3
- Fixed a crash with Vitrail on Minecraft 26.3
- Fixed a Vulkan crash with RenderScale on Minecraft 26.3
- Fixed a Vulkan crash with Salt's SSAA and upscaling
- Fixed Alt+Tab showing the last frame instead of the desktop in exclusive fullscreen on Vulkan
- Fixed Cubes Without Borders switching players from Borderless to Exclusive fullscreen
- Fixed clicks being dropped during resource reloads on the title screen
- Ported Noxesium's vanilla bug fixes (piston AO flicker, rider teleport desync, MC-301281, mouse button resync, MC-577, creative tab page clamp)
- Faster model loading on item-heavy resource packs
- Occlusion culling reacts sooner when a block is close to the camera
- Capture-Friendly Borderless now states its FPS cost

## 1.4.42
- Sodium Extra's FPS counter no longer does work until its overlay is turned on

## 1.4.41
- Fixed Minecraft 26.4 resetting Vulkan to Default in a shared options.txt, which made older versions fall back to OpenGL. Instances that were already reset get Vulkan back once
- Fixed a crash on startup with CWB on Minecraft 26.4
- Fixed a crash on startup with zakoopt
- Fixed Essential crashing on Vulkan on Minecraft 1.21.11 and 26.1
- Fixed a crash on Minecraft 26.2 with Vulkan when a resource pack shader fails to compile

## 1.4.40
- Added support for Minecraft 26.4, including Sodium 0.9.4 but not Iris yet
- Improved recovery when the game didn't finish starting on Vulkan

## 1.4.39
- Fixed a crash on Vulkan when a resource pack shader fails to compile

## 1.4.38
- Added support for Sodium 0.9.4 on Minecraft 26.1.2 and 26.2, and Sodium 0.8.14 on Minecraft 1.21.1
- Improved particle rendering performance by collecting large particle groups on several threads
- Improved entity rendering performance
- Improved OpenGL performance on Minecraft 26.3 by skipping redundant framebuffer switches
- Added an option to keep persistent buffers on NVIDIA with OpenGL on Minecraft 26.3 (off by default)

## 1.4.37
- Fixed a crash on OpenGL with mods that use Render Chest for glow such as SBO, Skyblocker, and SkyHanni
- Fixed glow from mods that use Render Chest such as SBO, Skyblocker, and SkyHanni not working
