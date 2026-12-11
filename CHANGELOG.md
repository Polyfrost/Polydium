## Unreleased changes
- Improved compatibility with other mods by replacing conflict-prone mixins with safer alternatives
- Fixed some optimizations sometimes not applying depending on mod load order
- Reduced the overhead of Polydium's hooks in hot rendering paths such as entities, text, particles, and chunks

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
