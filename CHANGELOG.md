## Unreleased changes
- Stopped Vulkan from picking software (CPU) devices, like Minecraft 26.4, unless `-Drenderpearl.vulkan.allowcpudevice` is set
- Sped up resource reloads with Vulkan on Minecraft 1.21.11 and 26.1 by building depthless pipeline variants only when first needed
- Sped up resource reloads on Minecraft 26.3 by compiling only the shaders the current video settings use
- Improved Vulkan performance by leaving the depth buffer out of GUI, post effect, panorama, and glowing outline passes that don't use it
- Improved performance of the Dinnerbone, Grumm, jeb_, and Toast mob name checks, and of ambient particle biome lookups on Minecraft 1.21.1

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
