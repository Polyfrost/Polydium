## Unreleased changes
- Fixed GUI item icons overlapping with PolyCompose's enlarged icons
- Enchanted flat items in GUIs are now cached, with the glint drawn on top (1.21.8+)
- Blur+ fade times can be set to 0 ms for instant GUI blur

## 1.4.27
- Stopped Hotwire from opening over the main menu on first launches

## 1.4.26
- Fixed a likely GPU hang from indirect draws on Intel Mesa
- Fixed terrain flickering on OpenGL without buffer storage, such as Intel UHD on Windows
- Fixed a Flashback crash when its ImGui library can't load
- Fixed Xaero's World Map caches under Vulkan for 1.44 and above
- Fixed a crash on Vulkan device loss
- Fixed pack core shaders on Vulkan that use built-in uniforms or line continuations
- Cheaper Sodium section copy cache cleanup on versions below 26.1
- Smoother frame pacing with the frame limiter, and under Ixeris
- Better frame pacing under Slipstream on macOS
- Faster texture loading through quicker mip coverage and solidify
- Raw OpenGL toasts now show readable mod names
