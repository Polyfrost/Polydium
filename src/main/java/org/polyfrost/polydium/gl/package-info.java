/**
 * An OpenGL implementation on top of the Vulkan backend, for mods that call LWJGL's bindings directly.
 */
@NullUnmarked // a GL context is mostly objects that may be unbound, which every entry point checks itself
package org.polyfrost.polydium.gl;

import org.jspecify.annotations.NullUnmarked;
