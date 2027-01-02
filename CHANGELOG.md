# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.5.4] - 2027-01-02

### Changed

- Faster world loading screen on Minecraft 1.21.11 and newer
- Less CPU work for occlusion culling while moving on Minecraft 1.21.11 and newer
- Early Swapchain Acquire no longer waits when no screen image is free yet, and takes the image at the normal time instead, on Minecraft 26.2 and newer

### Fixed

- Fixed Early Swapchain Acquire lowering FPS on Vulkan with VSync off when no screen image is free yet on Minecraft 1.21.11 and 26.1
- Fixed rain fog flickering between full fog and no fog when the game runs at very low FPS on Minecraft 1.21.11 and newer (MC-298558)
- Fixed Iris and Particle Core turning off faster drawing of text, items, and entity models on Minecraft 1.21.1
- Fixed the last world staying in memory after leaving it, until joining another one, on Minecraft 26.1 and newer
- Fixed Tooltip Scroll pushing item tooltips off the screen while scrolling the creative inventory
- Fixed WikiRenderer's area pictures showing mob shadows on blocks outside the area
- Fixed the game crashing at startup with early alphas of AsyncParticles on Minecraft 26.1 and 26.2: 26.1.0b-alpha.1 to 26.1.0c-alpha.3 and 26.2.0c-alpha.1 to 26.2.0c-alpha.3 are now marked as incompatible
- Fixed a crash when a mod uploads, clears, or reads part of a texture while the world is being drawn on Minecraft 26.3, and when it reads one on Minecraft 26.4
- Fixed parts of the screen being cut off when the area a mod or menu draws in was changed between two render passes, on OpenGL on Minecraft 1.21.11 and 26.1
- Fixed mods getting old pixels when they read part of a texture right after it was cleared, on Vulkan with AMD and Intel GPUs on Minecraft 1.21.11 to 26.3
- Fixed Hoplite's required resource pack failing to load, on Vulkan on Minecraft 1.21.11 and 26.1
- Fixed items and other models turning black or looking wrong with resource packs whose shaders leave out some vertex data, such as Hoplite's, on Vulkan on Minecraft 1.21.11 and 26.1

## [1.5.3] - 2026-12-26

### Added

- Added support for Sodium 0.8.15 on Minecraft 1.21.1
- Added a warning to the log when Polydium's Sodium optimizations are off because the installed Sodium version isn't supported

### Changed

- Faster checks for the Dinnerbone, Grumm, jeb_, and Toast names on Minecraft 26.3 and older, most of all on 1.21.1
- Faster ambient particle biome lookups on Minecraft 1.21.1
- Faster resource reloads on Minecraft 26.3: most shaders for Improved Transparency are now compiled when it is first used
- Faster resource reloads on Vulkan on Minecraft 1.21.11 and 26.1
- Vulkan no longer runs on the CPU when there is no supported GPU on Minecraft 1.21.11 to 26.3: the game falls back to OpenGL instead, like on 26.4

### Fixed

- Fixed OneConfig turning off faster drawing of text, items, and entity models on Minecraft 1.21.1 (it is still off with Iris or Particle Core)

## [1.5.2] - 2026-12-26

### Fixed

- Fixed a crash on Vulkan when drawing Essential's cosmetics on Minecraft 1.21.11 and 26.1

## [1.5.1] - 2026-12-26

### Changed

- Improved performance with many mobs on Minecraft 26.2 and newer: their models stay on the GPU, and only one small matrix per body part is sent each frame
- Improved FPS on macOS with OpenGL when GLA is installed
- Faster distant terrain on the GPU with Sodium and RGSS texture filtering on Minecraft 1.21.11 and newer
- The vignette is no longer drawn while it is fully black and changes nothing, on Minecraft 1.21.11 and newer
- Faster rendering with many mobs, most of all with Entity Texture Features or Entity Model Features installed and no resource pack that uses them
- Faster rendering with thousands of particles on screen on Minecraft 1.21.11 and newer
- Fewer framebuffer switches on OpenGL with NVIDIA GPUs on Minecraft 1.21.11 and newer
- Stopped logging warnings about mods that aren't installed
- Updated to OneConfig 1.12.1
- Raised the minimum Fabric Loader version to 0.19.5, and to 0.20.1 on Minecraft 26.4

### Fixed

- Fixed invisible text and player names with resource packs that have outdated core shaders on Minecraft 1.21.11, 26.1 and 26.2
- Fixed a crash on startup when Fabric API's Indigo config file is corrupted: it is reset, and a copy of the broken file is kept next to it
- Fixed a crash when joining a world with Immersive Portals and Sodium installed, on OpenGL
- Fixed a crash on Vulkan on Minecraft 1.21.11 and newer when a mod adds a chat message from another thread, such as Simple Voice Chat when it can't open a microphone
- Fixed a crash with shader packs on Vulkan and mods that read the terrain draw list, such as PvPInsight, on Minecraft 1.21.11, 26.1 and 26.2
- Fixed scrambled recordings with some game capture software on OpenGL on Minecraft 1.21.11 and newer
- Fixed a crash on Vulkan when another mod shows or skips a frame itself, such as Essential's screenshot frame or Flashback exporting, on Minecraft 1.21.11 and newer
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
- Fixed AsyncParticles versions older than 21.11.2.6 (1.21.11) and 26.1.2.8 (26.1) not being marked as incompatible
- Fixed changes by other mods being skipped in some methods that Polydium replaces

## [1.5.0] - 2026-12-22

### Added

- Added support for Iris shader packs on Vulkan on Minecraft 1.21.11, 26.1, and 26.2 (needs Iris installed)
- Added a one-time popup and a "Try Vulkan" button in the shader menu for shader users on OpenGL

### Changed

- Improved performance on Vulkan with Iris installed and no shader pack on
- Shorter freezes when many chunks load or unload at once, such as with Bobby

### Fixed

- Fixed resource packs that replace the cloud shader (such as Faithless) failing to load on Vulkan on Minecraft 1.21.11
- Fixed some Flashback replays failing to open or getting stuck on the loading screen
- Fixed a freeze when leaving a Flashback replay
- Fixed the Subtract, Darken, and Lighten blend modes of PolyCrosshair, PolyHitbox, and OverflowParticles looking additive on Vulkan on Minecraft 1.21.11 and 26.1
- Fixed shader packs using deleted Vulkan objects after being turned off and on, reloaded, or switched on Minecraft 1.21.11, 26.1, and 26.2
- Fixed shader packs drawing decorated pots with the entity shader on Vulkan on Minecraft 1.21.11
- Fixed the first person hand disappearing with Gnetum and no shader pack on Minecraft 26.2 and newer
- Fixed the game getting stuck on launch when TierTagger can't reach its tierlist server

## [1.4.48] - 2026-12-20

### Fixed

- Fixed a crash on startup with Cubes Without Borders on Vulkan on Minecraft 26.4.1

## [1.4.47] - 2026-12-19

### Added

- Added support for Minecraft 26.4.1

### Changed

- Faster entity culling with Sodium on Minecraft 26.3 and newer

### Fixed

- Fixed a crash with Iris 1.12.5 when many particles are on screen, and particles showing as the wrong type to shader packs
- Fixed a crash on startup with AsyncParticles and Iris on Vulkan on Minecraft 1.21.11 and 26.1
- Fixed nearby terrain, the hand and the HUD disappearing with Distant Horizons and no shaderpack on Minecraft 1.21.1
- Fixed resource packs being removed on Vulkan when a shader uses a reserved GLSL word such as `active`, `filter` or `input` as a variable name
- Fixed a possible crash when scrolling on Minecraft 26.4
- Fixed a crash when it rains with Serene Seasons on Minecraft 1.21.1
- Fixed Iris shaders crashing on Vulkan when the system language uses non-Latin digits
- Fixed a crash with Bobby's Dynamic Multi World when several worlds merge into each other
- Fixed a Flashback crash from zero-size UI areas on Minecraft 26.2 and 26.3

## [1.4.46] - 2026-12-17

### Changed

- Improved compatibility with other mods by replacing conflict-prone mixins with safer alternatives
- Reduced the overhead of Polydium's hooks in hot rendering paths such as entities, text, particles, and chunks
- Faster particle rendering for plain particles
- Smoother frames on ticks with animated textures, which now update in the frame after the tick
- Occlusion culling now turns itself off when it does not make frames faster
- Less render thread waiting when occlusion culling rebuilds while flying

### Fixed

- Fixed fog, stars and comets from Atmospherics drawing over terrain
- Fixed obfuscated text shaking (MC-302569)
- Fixed some optimizations sometimes not applying depending on mod load order

## [1.4.45] - 2026-12-16

### Fixed

- Fixed a crash when minimizing the game on older Intel GPUs with OpenGL on Windows
- Fixed crashes and errors in mods that use the Iris API, such as Wakes, on Vulkan with Iris installed
- Fixed Polytone kicking players to the title screen on resource reload

## [1.4.44] - 2026-12-15

### Changed

- The Default graphics API now tries Vulkan first on Minecraft 26.4 like vanilla, also on integrated GPUs (#178)
- Integrated GPUs now get OpenGL selected explicitly instead of being left on Default, so the graphics API setting shows what is used
- Reduced the freeze with Bobby when the server unloads many chunks at once
- Faster GUI rendering with enchanted items, shields, compasses and clocks in the inventory or hotbar
- Faster text rendering in lobbies with many nametags
- Fewer framebuffer switches on OpenGL on Minecraft 1.21.11 to 26.2

### Removed

- Dropped support for Iris versions older than 1.12 on Minecraft 26.3

### Fixed

- Fixed Entity Texture Features random and dyed textures (such as Fresh Animations sheep) all showing as one variant
- Fixed Iris shaders rendering the world washed out on Minecraft 1.21.1 unless F3 or a highlighted inventory slot was on screen
- Fixed broken shaderpack lighting and shadows with Iris on Vulkan on Minecraft 26.3 (#185)
- Fixed Iris shader packs that scale a pass (such as Foxy) drawing the world in a small box in the corner on Vulkan
- Fixed the game freezing on world join with Simple Voice Chat's microphone

## [1.4.43] - 2026-12-12

### Added

- Added support for Iris on Minecraft 26.4

### Changed

- Faster model loading on item-heavy resource packs
- Occlusion culling reacts sooner when a block is close to the camera
- Capture-Friendly Borderless now states its FPS cost

### Fixed

- Fixed the game sitting at 1 FPS after raising render distance, and stutter when loading chunks, on Intel GPUs with Mesa (Linux) OpenGL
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

## [1.4.42] - 2026-12-11

### Changed

- Sodium Extra's FPS counter no longer does work until its overlay is turned on

## [1.4.41] - 2026-12-11

### Fixed

- Fixed Minecraft 26.4 resetting Vulkan to Default in a shared options.txt, which made older versions fall back to OpenGL. Instances that were already reset get Vulkan back once
- Fixed a crash on startup with CWB on Minecraft 26.4
- Fixed a crash on startup with zakoopt
- Fixed Essential crashing on Vulkan on Minecraft 1.21.11 and 26.1
- Fixed a crash on Minecraft 26.2 with Vulkan when a resource pack shader fails to compile

## [1.4.40] - 2026-12-09

### Added

- Added support for Minecraft 26.4, including Sodium 0.9.4 but not Iris yet

### Changed

- Improved recovery when the game didn't finish starting on Vulkan

## [1.4.39] - 2026-12-08

### Fixed

- Fixed a crash on Vulkan when a resource pack shader fails to compile

## [1.4.38] - 2026-12-08

### Added

- Added support for Sodium 0.9.4 on Minecraft 26.1.2 and 26.2, and Sodium 0.8.14 on Minecraft 1.21.1
- Added an option to keep persistent buffers on NVIDIA with OpenGL on Minecraft 26.3 (off by default)
- Added a popup when the graphics backend switches

### Changed

- Improved particle rendering performance by collecting large particle groups on several threads
- Improved entity rendering performance
- Improved OpenGL performance on Minecraft 26.3 by skipping redundant framebuffer switches

### Fixed

- Fixed stutter from fence batching on OpenGL
- Fixed input being blocked while the reload overlay is hidden

## [1.4.37] - 2026-12-07

### Fixed

- Fixed a crash on OpenGL with mods that use Render Chest for glow such as SBO, Skyblocker, and SkyHanni
- Fixed glow from mods that use Render Chest such as SBO, Skyblocker, and SkyHanni not working

## [1.4.36] - 2026-12-07

### Fixed

- Fixed a crash on Minecraft 1.21.1 with Particle Core and LambDynLights

## [1.4.35] - 2026-12-07

### Added

- Added support for Iris 1.12 on Minecraft 26.3

## [1.4.34] - 2026-12-07

### Added

- Added support for Sodium 0.9.4 on Minecraft 26.3

### Changed

- Updated to OneConfig 1.11.0
- Enabled optimizations that were limited to some Minecraft versions on every supported version
- Capped the immediate draw buffer at 32 MB and shrank it when idle
- Shield Status no longer redraws GUI shields every frame

### Removed

- Dropped support for Minecraft 1.21.4–1.21.10

### Fixed

- Fixed a crash on macOS when quitting during a resource reload

## [1.4.33] - 2026-12-06

### Added

- Added an API for mods like PolyReflex to hook into the Vulkan backend

### Changed

- Marked AsyncParticles versions older than 21.11.2.6 (1.21.11), 26.1.2.8 (26.1), and 26.2.0c-alpha.4 (26.2) as incompatible
- Improved terrain rendering performance on Intel integrated GPUs by using batched multidraw instead of multi-draw indirect

### Removed

- Removed Vulkan compatibility for Odin and Stella on Minecraft 1.21.11 and 26.1, since SkyBlock can no longer be played on these versions

## [1.4.32] - 2026-12-04

### Fixed

- Fixed a crash when rendering on the Vulkan backend on Minecraft 26.2

## [1.4.31] - 2026-12-04

### Changed

- Enabled several optimizations on more Minecraft versions
- Ported missing fixes between the native and backported Vulkan backends
- Stopped using indirect terrain drawing on GPUs where vanilla disables multi-draw indirect, such as older Intel GPUs on OpenGL

### Removed

- Removed the Hotwire tripwire workaround, as Hotwire 0.9.7.2-beta fixes the issue

### Fixed

- Fixed lag spikes and particle tick crashes from particle air collision when running alongside Hotwire

## [1.4.30] - 2026-12-03

### Changed

- Updated to OneConfig 1.10.4

### Fixed

- Fixed a crash on launch with Jab's Fixed Minecraft

## [1.4.29] - 2026-12-02

### Added

- API: Added PolydiumText API for mod developers

## [1.4.28] - 2026-12-02

### Added

- Added Capture-Friendly Borderless, an option to stop Discord stream freezes in Cubes Without Borders borderless on Windows Vulkan (1.21.11+)
- Added Shade & Saturation Slider support on Vulkan terrain

### Changed

- Cubes Without Borders fullscreen state now syncs with options.txt, and its windowed mode is renamed to Compatibility Borderless
- Undoes the automatic Vulkan switch when it lands on an integrated GPU
- Vulkan allocations stay within the memory budget on integrated GPUs
- Skipped Hotwire tripwire work for mods it isn't watching
- Enchanted flat items in GUIs are now cached, with the glint drawn on top (1.21.8+)

### Removed

- Removed the Experimental Borderless toggle; use Cubes Without Borders instead

### Fixed

- Fixed no sound after a resource pack reload with Audio Device Reuse
- Fixed Cosmetica icons missing from cached text
- Fixed GUI item icons overlapping with PolyCompose's enlarged icons

## [1.4.27] - 2026-12-01

### Fixed

- Stopped Hotwire from opening over the main menu on first launches

## [1.4.26] - 2026-12-01

### Changed

- Cheaper Sodium section copy cache cleanup on versions below 26.1
- Smoother frame pacing with the frame limiter, and under Ixeris
- Better frame pacing under Slipstream on macOS
- Faster texture loading through quicker mip coverage and solidify
- Raw OpenGL toasts now show readable mod names

### Fixed

- Fixed a likely GPU hang from indirect draws on Intel Mesa
- Fixed terrain flickering on OpenGL without buffer storage, such as Intel UHD on Windows
- Fixed a Flashback crash when its ImGui library can't load
- Fixed Xaero's World Map caches under Vulkan for 1.44 and above
- Fixed a crash on Vulkan device loss
- Fixed pack core shaders on Vulkan that use built-in uniforms or line continuations

## [1.4.25] - 2026-11-29

### Fixed

- Fixed a crash with Mount Opacity 1.2.6 and above

## [1.4.24] - 2026-11-28

### Changed

- Vulkan no longer acquires swapchain images while minimized
- Vulkan stays selected after one unfinished start once it has worked before
- Pre-26.3 resource packs now only drop their core shaders instead of the whole pack
- Better Vulkan FPS on AMD by keeping render targets in attachment layouts
- Better Vulkan FPS on Windows by picking the present path from measured frame times
- Faster Vulkan mailbox present, GL indirect terrain and GL buffer creation
- Skips Iris reloads when no shader pack is involved
- Ported more Vulkan and OpenGL fixes to older versions

### Fixed

- Fixed animated item textures freezing in the hotbar and inventory when another mod also draws item icons, such as VanillaHUD with PolyCompose
- Fixed a permanent freeze on OpenGL when the world is rendered several times in one frame, such as when leaving a server with Smooth Loading Screen
- Fixed Mount Opacity making spectator-visible entities opaque
- Fixed upscaled sprite transparency with Sodium item models
- Fixed Bobby sky fog using stale data
- Fixed compatibility with mods that read the camera fluid, and with mods that own the main render pass
- Fixed Vulkan crashing on shutdown, and on drivers without synchronization2

## [1.4.23] - 2026-11-24

### Changed

- Skipped the GL fence poll for in-flight staged buffer recycles
- Cached the Shield Status shield check per model

### Fixed

- Fixed a crash on render types without OIT pipelines
- Fixed a crash from a null GLFW input handle on Vulkan
- Fixed the Vulkan crash recheck treating native out-of-memory errors as a failed start

## [1.4.22] - 2026-11-23

### Added

- Added an Experimental Borderless option on 26.3 (Windows), which makes borderless fullscreen exactly monitor-sized so Windows stops compositing it, for higher FPS. Off by default

### Fixed

- Fixed a crash with Essential on 26.3

## [1.4.21] - 2026-11-23

### Changed

- Cut per-frame allocations (nametag sorting, entity names, text, armor stands, Vulkan render passes) for fewer GC stutters

### Fixed

- Fixed compatibility with BetterClouds

## [1.4.20] - 2026-11-21

### Changed

- Improved occlusion culling performance by splitting it in parallel
- Debug line normals are now transformed once per line
- Polydium now refuses to start Streamproof on Vulkan
- Polydium now switches to Vulkan after an OpenGL driver load crash

### Removed

- Removed a faulty optimization mixin

### Fixed

- Fixed quad draws being sorted outside outline scissor groups
- Particle layers without an OIT pipeline now fall back to vanilla's
- The graphics backend is now only reset after an unfinished Vulkan start
- The Default graphics backend is now restored after vanilla's forced OpenGL start

## [1.4.19] - 2026-11-18

### Fixed

- Fixed a Vulkan crash when a mod or resource pack draws with a texture after it was closed

## [1.4.18] - 2026-11-18

### Fixed

- Fixed performance issues with wWaypoints

## [1.4.17] - 2026-11-18

### Fixed

- Fixed block break particles being dark
- Sky light sources dropped by ScalableLux are now rebuilt
- Fixed a Sodium visible chunk count crash without a level

## [1.4.16] - 2026-11-17

### Fixed

- Fixed Distant Horizons compatibility
- Fixed owo-lib compatibility on 1.21.11 to 26.1.2 with Vulkan

## [1.4.15] - 2026-11-16

### Fixed

- Fixed not being able to use Polydium with mods that declare themselves incompatible with GPU Booster
- Fixed a crash on world join with HDR Mod and Iris shaders on Vulkan (#37)

## [1.4.14] - 2026-11-16

### Changed

- Sprites are now only marked from visible sections, which fixes a performance regression compared to Sodium
- Optimized EMF and ETF slightly
- Optimized model cube rendering slightly
- Optimized villager texture rendering

## [1.4.13] - 2026-11-15

### Changed

- Optimized LambdaBetterGrass a bit

### Fixed

- Fixed Vulkan choices not being retroactively fixed, again

## [1.4.12] - 2026-11-15

### Changed

- Mirrored Argentum's FPS limit format

## [1.4.11] - 2026-11-15

### Fixed

- Fixed Vulkan reverting after an unrelated crash

## [1.4.10] - 2026-11-15

### Changed

- Improved FPS with Tier Tagger, Sodium Extra, and Entity Culling

### Fixed

- Fixed Vulkan sometimes not finding the user's GPU

## [1.4.9] - 2026-11-14

### Changed

- Improved particle performance with Particle Core: more vanilla particles now tick off the main thread on 1.21.10+
- Improved particle collision performance on 1.21.1+
- Improved Flashback replay performance by not loading chunks for entities far from the player on 26.1+
- Vulkan is now unavailable on 1.21.11 with CatLean installed, as it only supports OpenGL

### Fixed

- Fixed a crash on the first frame with Vulkan on 1.21.11 and 26.1.x when using an unsupported Sodium version; Polydium now stays on OpenGL and logs a warning
- Fixed the Vulkan/OpenGL choice being reset when switching between game versions that share one game directory (e.g. OneClient)
- Fixed the game breaking every frame with Vulkan after a mod left a render pass open, including during Flashback exports
- Fixed hitboxes and block outlines turning into huge triangles with Vulkan on 1.21.11 on AMD GPUs
- Fixed "PreparedFrame already in use" errors every frame after a crash-recovery mod caught a render error on 26.2+
- Fixed a crash with Iris shaders when glowing entities are visible to the shadow pass on 1.21.11 and 26.1.x
- Fixed a crash when another mod queried Iris' config on the Vulkan backend

## [1.4.8] - 2026-11-14

### Changed

- Updated to OneConfig 1.7.1

### Fixed

- Fixed Cirrus's aurora with Deferred Sky enabled
- Fixed terrain inside explosion craters sometimes rendering invisible on Vulkan with Sodium 0.8

## [1.4.7] - 2026-11-13

### Fixed

- Fixed a crash with certain mods using GLSL shaders, such as Xaero's Minimap, with Vulkan on 1.21.11 and 26.1.x

## [1.4.6] - 2026-11-12

### Added

- Added Distant Horizons compatibility with Deferred Sky

### Changed

- Occlusion culling now only retests new sections
- Memoized particle air collision
- Forcefully gutted GPU Booster
- Outdated Sodium versions that crash with Polydium (e.g. below 0.8.12 on 1.21.11) are now rejected with a clear error on launch

### Fixed

- Fixed the graphics API being cut off in Sodium
- Fixed shaders with GL-only patterns failing to compile on Vulkan
- Fixed the sky with OverflowAnimations

## [1.4.5] - 2026-11-11

### Changed

- Optimized allocations in Sodium code

### Fixed

- Fixed horrible chunk graphical corruption on Intel Arc GPUs
- Fixed compatibility with Iris on 26.2+
- Fixed parallel block state cache initialization
- Fixed low FPS when rendering block displays

## [1.4.4] - 2026-11-11

### Fixed

- Fixed mods that call OpenGL directly crashing the game on the Vulkan backend for 1.21.11 and 26.1.x. A notification now names any mod that may render incorrectly because of it

## [1.4.3] - 2026-11-10

### Fixed

- Fixed Reflex AntiLag crashing the game on the Vulkan backend
- Fixed chunk issues with Intel OpenGL
- Fixed items rendering weirdly with Gnetum

## [1.4.2] - 2026-11-10

### Changed

- Updated to OneConfig 1.6.2+post.1

### Removed

- Removed the `polydium.disableAll` JVM argument, as Polydium can now simply be disabled like any other mod

### Fixed

- Fixed Hide Reload Overlay misbehaving alongside Remove Reloading Screen (#15)
- Fixed the screen going black for a few seconds after joining some servers. Hide Level Loading Screen was replaced by Skip Level Loading Delay on 1.21.10+ (#18)

## [1.4.1] - 2026-11-10

### Added

- Added Vulkan support to 1.21.11 and 26.1.2
- Added a prompt to switch to Vulkan
- Added HUD caching to Xaero's Minimap
- Added a notice when VulkanMod is installed
- Added the `-Dpolydium.disableAll=true` JVM argument to disable Polydium entirely
- Added a toggle for occlusion culling
- Added compatibility with Cirrus and Nuit

### Changed

- Updated to OneConfig 1.6.2
- Optimized FPS further. In intense scenarios, average FPS increases by up to 38%, and 1% lows by up to 35% in our testing
- Occlusion culling is now on by default, which should improve FPS by 10~30% in GPU-bound scenarios
- Raised the FPS limit cap to 1500
- Lowered Vulkan requirements, allowing it to run on more hardware (mirrors 26.4-snapshot.1)
- Polydium now only falls back from Vulkan after crashes that are actually Vulkan-related
- Backported Iris behavior with Vulkan enabled on 1.21.11 and 26.1.2
- Improved compatibility with other mods that modify the same game, Sodium or Iris code as Polydium
- Improved Punchy's performance
- Improved Xaero's Minimap caching further
- The VulkanMod notice is no longer shown on Minecraft versions where Polydium doesn't have a Vulkan backend
- Dropped items now reuse their render state between frames
- Reduced per-frame allocations with Entity Culling's block entity checks
- Improved frame pacing on macOS when Slipstream is installed
- Reduced CPU stalls on the Vulkan backend by allowing a third frame in flight
- Backported performance improvements from 26.2 to 26.1.2 and 1.21.11
- Reduced overhead when rendering items with Sodium
- Reduced CPU overhead on the Vulkan backend by disabling diagnostic checkpoints by default
- Reduced VRAM usage after resource reloads on the Vulkan backend
- Stopped offering the Vulkan backend on integrated GPUs
- Reduced overhead of OpenGL buffer uploads
- Improved window resize and minimize handling on the Vulkan backend on 26.1.2 and 1.21.11
- Reduced overhead of 3D Skin Layers checking resource packs for player skins
- Improved terrain rendering performance with Sodium on OpenGL on 26.2 and above

### Fixed

- Fixed scissors on Vulkan on 26.1.2 and 1.21.11
- Fixed Sodium Extra's reduced resolution on macOS
- Fixed crashes and title screen hangs on Vulkan with mods that add custom texture formats, such as Skyblocker
- Fixed depth-tested entity glow from mods such as Skyblocker and SkyHanni showing through walls with Vulkan on 1.21.11 and 26.1
- Fixed an "Out of stack space" crash on launch with Vulkan on 1.21.11 on some GPUs, mainly NVIDIA
- Fixed a crash on launch with Vulkan on 26.1 when using Sodium 0.8
- Fixed a crash with Cubes Without Borders when using a custom fullscreen resolution with Vulkan
- Fixed the game getting stuck on "Preparing for world creation" with Vulkan on 1.21.11 when there are no singleplayer worlds
- Fixed a crash with Xaero's Minimap's entity radar set to icons on Polydium's Vulkan backend on 1.21.11/26.1
- Fixed the automatic Vulkan switch never turning on, since the GPU check ran too early in startup to see the GPU
- Fixed broken leaf textures with ModernFix (#6)
- Fixed initial startup lag (#7)
- Fixed Sodium Extra's resolution reducer applying on non-Retina displays (#5)
- Fixed sky optimizations conflicting with Skyboxify
- Fixed a crash with Impact Frames when attacking on Polydium's Vulkan backend on 1.21.11/26.1
- Fixed a long freeze when leaving water with Skyboxify custom skies
- Fixed OpenGL error spam from `glFlushMappedNamedBufferRange` on 26.2 (#10)
- Fixed a dark square appearing below the player with OverflowAnimations' legacy sky (#13)
- Fixed a crash when exporting Flashback replays on the Vulkan backend with Sodium
- Fixed Punchy's performance issues
- Fixed sky deferral being disabled by Skyboxify
- Fixed the reload overlay gate breaking sometimes
- Fixed compatibility with OneConfig 1.6.0
- Fixed the "Unlimited" FPS limit being capped at 260 on 1.21.11 and below
- Fixed a crash on launch and broken post-processing effects with VulkanMod
- Fixed game inputs being bricked after a resource reload if Hide Reload Overlay is enabled with kennytvs-epic-force-close-loading-screen-mod-for-fabric installed
- Fixed a crash with the Not Enough FPS mod
- Fixed a crash on Vulkan with GPUs that lack push descriptor support, such as older AMD APUs
- Fixed Graphics API switching away from Vulkan when it wasn't supposed to
- Fixed compatibility with Sodium FPS Cap Fix and Not Enough FPS
- Fixed a crash on some GPUs when joining a world for the first time or hovering the Vulkan graphics API option
- Fixed a crash on the Vulkan backend with mods that rely on OpenGL keeping the previous transforms bound, such as Teamviewer (Hoplite)
- Fixed a crash when opening the OneConfig menu on the Vulkan backend ("Cannot wait on a fence for the current submit")
- Fixed a crash when using Vitrail Shaders with an active shader pack
- Fixed missing shadows and sunlight when using Vitrail Shaders with an active shader pack
- Fixed text on signs and name tags wobbling with View Bobbing when using Vitrail Shaders with an active shader pack
- Fixed text caching falling behind when a frame draws more text than the cache holds, such as rooms full of signs
- Fixed VRAM growing with every Iris shader or resource reload on 26.3
- Stopped the log spam when mods poll unbound keybinds
- Fixed depth corruption on the Vulkan backend at small window sizes with post effects that read the main depth buffer
- Fixed a crash with Sodium 0.9.3-beta.2 and above
- Fixed stutters with occlusion culling
- Fixed audio not switching over when the output device changes
- Fixed JourneyMap compatibility with the Vulkan backend on 1.21.11
- Fixed OpenGL library loading on Linux under X11 on 26.3
- Fixed a crash on the Vulkan backend during resource reloads, including at startup, on 26.2 and below
- Fixed crater holes not working well with occlusion culling

## [1.0.6] - 2026-10-14

### Changed

- Stopped spark from running background profiles in singleplayer

### Fixed

- Ported Iris's fix for uppercase paths

## [1.0.5] - 2026-10-13

### Changed

- Updated to OneConfig 1.4.1

### Fixed

- Fixed a random crash when reloading resources on Minecraft 26.3

## [1.0.4] - 2026-10-13

### Fixed

- Fixed a crash on launch with VulkanMod

## [1.0.3] - 2026-10-13

### Fixed

- Fixed Iris pack GL state corruption
- Fixed textures being rendered weirdly

## [1.0.2] - 2026-10-13

### Changed

- Improved compatibility with other mods that modify the same code as Polydium's optimizations
- Set Vulkan as the default Graphics API on 26.2+ for dGPUs
- Backported vanilla improvements done in 26.3

## [1.0.1] - 2026-10-12

### Changed

- Kept idle staged vertex buffers around for a second instead of reallocating them every frame
- Skipped the work Iris does every frame while no shaderpack is in use
- Sped up Skyboxify event dispatch and skybox extraction
- Sped up wWaypoints dimension and hide-cycle lookups
- Faster underline and strikethrough text rendering

## [1.0.0] - 2026-10-12

### Added

- Initial release
