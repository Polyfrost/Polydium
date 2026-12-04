## Unreleased changes
- Enabled several optimizations on more Minecraft versions
- Ported missing fixes between the native and backported Vulkan backends
- Stopped using indirect terrain drawing on GPUs where vanilla disables multi-draw indirect, such as older Intel GPUs on OpenGL
- Removed the Hotwire tripwire workaround, as Hotwire 0.9.7.2-beta fixes the issue
- Fixed lag spikes and particle tick crashes from particle air collision when running alongside Hotwire
