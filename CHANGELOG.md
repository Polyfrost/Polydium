## Unreleased changes
- Marked AsyncParticles versions older than 21.11.2.6 (1.21.11), 26.1.2.8 (26.1), and 26.2.0c-alpha.4 (26.2) as incompatible
- Removed Vulkan compatibility for Odin and Stella on Minecraft 1.21.11 and 26.1, since SkyBlock can no longer be played on these versions
- Improved terrain rendering performance on Intel integrated GPUs by using batched multidraw instead of multi-draw indirect
- Added an API for mods like PolyReflex to hook into the Vulkan backend
