## Unreleased changes
- Faster GUI drawing when the F3 screen shows many lines
- Fixed the game sitting at 1 FPS after raising render distance, and stutter when loading chunks, on Intel GPUs with Mesa (Linux) OpenGL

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
