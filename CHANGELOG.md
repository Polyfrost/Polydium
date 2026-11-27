## Unreleased changes
- Fixed the game sitting at 1 FPS after raising render distance on Intel GPUs with Mesa (Linux) OpenGL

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
