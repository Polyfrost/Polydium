package org.polyfrost.polydium.compat;

import com.mojang.logging.LogUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

public final class IntelSafePresent {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String VERTEX = """
            #version 330 core
            void main() {
                vec2 pos = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(pos * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D Source;
            uniform ivec4 SourceRect;
            uniform ivec4 DestRect;
            uniform int Level;
            out vec4 fragColor;
            void main() {
                vec2 t = (gl_FragCoord.xy - vec2(DestRect.xy)) / vec2(DestRect.zw - DestRect.xy);
                ivec2 texel = SourceRect.xy + ivec2(floor(t * vec2(SourceRect.zw - SourceRect.xy)));
                fragColor = texelFetch(Source, texel, Level);
            }
            """;

    private static boolean initialized;
    private static boolean broken;
    private static int program;
    private static int vao;
    private static int sampler;
    private static int sourceRectLocation;
    private static int destRectLocation;
    private static int levelLocation;

    private IntelSafePresent() {
    }

    public static boolean enabled() {
        return !broken && SodiumWorkarounds.intelBlitCrashWhenUnfocused();
    }

    public static boolean present(int srcFbo, int dstFbo, int srcX0, int srcY0, int srcX1, int srcY1,
                                  int dstX0, int dstY0, int dstX1, int dstY1) {
        if (srcX1 < srcX0 || srcY1 < srcY0 || dstX1 < dstX0 || dstY1 < dstY0)
            return false;

        if (srcX1 == srcX0 || srcY1 == srcY0 || dstX1 == dstX0 || dstY1 == dstY0)
            return true;

        if (!initialized && !init())
            return false;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            int prevRead = GL33C.glGetInteger(GL33C.GL_READ_FRAMEBUFFER_BINDING);
            GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, srcFbo);
            int type = GL33C.glGetFramebufferAttachmentParameteri(GL33C.GL_READ_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0, GL33C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE);
            int texture = type == GL33C.GL_TEXTURE
                    ? GL33C.glGetFramebufferAttachmentParameteri(GL33C.GL_READ_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0, GL33C.GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME)
                    : 0;
            int level = texture != 0
                    ? GL33C.glGetFramebufferAttachmentParameteri(GL33C.GL_READ_FRAMEBUFFER, GL33C.GL_COLOR_ATTACHMENT0, GL33C.GL_FRAMEBUFFER_ATTACHMENT_TEXTURE_LEVEL)
                    : 0;
            GL33C.glBindFramebuffer(GL33C.GL_READ_FRAMEBUFFER, prevRead);

            if (texture == 0)
                return false;

            int prevDraw = GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);
            int prevProgram = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
            int prevVao = GL33C.glGetInteger(GL33C.GL_VERTEX_ARRAY_BINDING);
            int prevActiveTexture = GL33C.glGetInteger(GL33C.GL_ACTIVE_TEXTURE);
            GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
            int prevTexture = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
            int prevSampler = GL33C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
            IntBuffer viewport = stack.mallocInt(4);
            GL33C.glGetIntegerv(GL33C.GL_VIEWPORT, viewport);
            IntBuffer polygonMode = stack.callocInt(2);
            GL33C.glGetIntegerv(GL33C.GL_POLYGON_MODE, polygonMode);
            ByteBuffer colorMask = stack.malloc(4);
            GL33C.glGetBooleani_v(GL33C.GL_COLOR_WRITEMASK, 0, colorMask);
            boolean blend = GL33C.glIsEnabledi(GL33C.GL_BLEND, 0);
            boolean depthTest = GL33C.glIsEnabled(GL33C.GL_DEPTH_TEST);
            boolean stencilTest = GL33C.glIsEnabled(GL33C.GL_STENCIL_TEST);
            boolean cull = GL33C.glIsEnabled(GL33C.GL_CULL_FACE);
            boolean logicOp = GL33C.glIsEnabled(GL33C.GL_COLOR_LOGIC_OP);
            boolean discard = GL33C.glIsEnabled(GL33C.GL_RASTERIZER_DISCARD);

            GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, dstFbo);
            GL33C.glViewport(dstX0, dstY0, dstX1 - dstX0, dstY1 - dstY0);
            GL33C.glPolygonMode(GL33C.GL_FRONT_AND_BACK, GL33C.GL_FILL);
            GL33C.glColorMaski(0, true, true, true, true);
            GL33C.glDisablei(GL33C.GL_BLEND, 0);
            GL33C.glDisable(GL33C.GL_DEPTH_TEST);
            GL33C.glDisable(GL33C.GL_STENCIL_TEST);
            GL33C.glDisable(GL33C.GL_CULL_FACE);
            GL33C.glDisable(GL33C.GL_COLOR_LOGIC_OP);
            GL33C.glDisable(GL33C.GL_RASTERIZER_DISCARD);
            GL33C.glUseProgram(program);
            GL33C.glUniform4i(sourceRectLocation, srcX0, srcY0, srcX1, srcY1);
            GL33C.glUniform4i(destRectLocation, dstX0, dstY0, dstX1, dstY1);
            GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
            GL33C.glUniform1i(levelLocation, level - GL33C.glGetTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_BASE_LEVEL));
            GL33C.glBindSampler(0, sampler);
            GL33C.glBindVertexArray(vao);

            GL33C.glDrawArrays(GL33C.GL_TRIANGLES, 0, 3);

            GL33C.glBindVertexArray(prevVao);
            GL33C.glBindSampler(0, prevSampler);
            GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, prevTexture);
            GL33C.glActiveTexture(prevActiveTexture);
            GL33C.glUseProgram(prevProgram);
            setEnabled(GL33C.GL_RASTERIZER_DISCARD, discard);
            setEnabled(GL33C.GL_COLOR_LOGIC_OP, logicOp);
            setEnabled(GL33C.GL_CULL_FACE, cull);
            setEnabled(GL33C.GL_STENCIL_TEST, stencilTest);
            setEnabled(GL33C.GL_DEPTH_TEST, depthTest);
            if (blend)
                GL33C.glEnablei(GL33C.GL_BLEND, 0);
            GL33C.glColorMaski(0, colorMask.get(0) != 0, colorMask.get(1) != 0, colorMask.get(2) != 0, colorMask.get(3) != 0);
            if (polygonMode.get(0) != 0)
                GL33C.glPolygonMode(GL33C.GL_FRONT_AND_BACK, polygonMode.get(0));
            GL33C.glViewport(viewport.get(0), viewport.get(1), viewport.get(2), viewport.get(3));
            GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, prevDraw);
        }

        return true;
    }

    private static void setEnabled(int cap, boolean enabled) {
        if (enabled)
            GL33C.glEnable(cap);
        else
            GL33C.glDisable(cap);
    }

    private static boolean init() {
        initialized = true;

        if (!GL.getCapabilities().OpenGL33) {
            broken = true;
            return false;
        }

        int vertex = compile(GL33C.GL_VERTEX_SHADER, VERTEX);
        int fragment = compile(GL33C.GL_FRAGMENT_SHADER, FRAGMENT);

        if (vertex == 0 || fragment == 0) {
            GL33C.glDeleteShader(vertex);
            GL33C.glDeleteShader(fragment);
            broken = true;
            return false;
        }

        int linked = GL33C.glCreateProgram();
        GL33C.glAttachShader(linked, vertex);
        GL33C.glAttachShader(linked, fragment);
        GL33C.glLinkProgram(linked);
        GL33C.glDetachShader(linked, vertex);
        GL33C.glDetachShader(linked, fragment);
        GL33C.glDeleteShader(vertex);
        GL33C.glDeleteShader(fragment);

        if (GL33C.glGetProgrami(linked, GL33C.GL_LINK_STATUS) == GL33C.GL_FALSE) {
            LOGGER.error("Polydium: failed to link the Intel present program, using glBlitFramebuffer: {}", GL33C.glGetProgramInfoLog(linked));
            GL33C.glDeleteProgram(linked);
            broken = true;
            return false;
        }

        program = linked;
        sourceRectLocation = GL33C.glGetUniformLocation(program, "SourceRect");
        destRectLocation = GL33C.glGetUniformLocation(program, "DestRect");
        levelLocation = GL33C.glGetUniformLocation(program, "Level");

        int prevProgram = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
        GL33C.glUseProgram(program);
        GL33C.glUniform1i(GL33C.glGetUniformLocation(program, "Source"), 0);
        GL33C.glUseProgram(prevProgram);

        vao = GL33C.glGenVertexArrays();
        sampler = GL33C.glGenSamplers();
        GL33C.glSamplerParameteri(sampler, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_NEAREST);
        GL33C.glSamplerParameteri(sampler, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_NEAREST);

        LOGGER.info("Polydium: presenting with a fullscreen draw instead of glBlitFramebuffer (Sodium INTEL_FRAMEBUFFER_BLIT_CRASH_WHEN_UNFOCUSED)");
        return true;
    }

    private static int compile(int type, String source) {
        int shader = GL33C.glCreateShader(type);
        GL33C.glShaderSource(shader, source);
        GL33C.glCompileShader(shader);

        if (GL33C.glGetShaderi(shader, GL33C.GL_COMPILE_STATUS) == GL33C.GL_FALSE) {
            LOGGER.error("Polydium: failed to compile the Intel present shader, using glBlitFramebuffer: {}", GL33C.glGetShaderInfoLog(shader));
            GL33C.glDeleteShader(shader);
            return 0;
        }

        return shader;
    }
}
