package org.polyfrost.polydium.vulkan;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;
//? if < 26.2 {
/*import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.io.IOException;
import java.io.InputStream;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.system.MemoryUtil;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import org.slf4j.Logger;
*///?}

public final class VersefallVulkan {
  private static final Map<String, String> SOURCES = new HashMap<>();

  private VersefallVulkan() {
  }

  static String shader(Identifier id, ShaderType type, String source) {
    if (!id.getNamespace().equals("polydium") || !id.getPath().startsWith("versefall/")) return source;
    String own = SOURCES.get(id.getPath() + (type == ShaderType.VERTEX ? ".vsh" : ".fsh"));
    return own != null ? own : source;
  }

  //? if < 26.2 {
  /*private static final Logger LOGGER = LogUtils.getLogger();
  private static final String BLOCK = "VersefallUniforms";
  private static final Pattern UNIFORM = Pattern.compile("\\buniform\\s+(\\w+)\\s+(\\w+)\\s*;");
  private static final Set<String> UNPROJECTS_DEPTH = Set.of("fx_storm", "fx_motion");
  private static final String GL_DEPTH = ", d * 2.0 - 1.0, 1.0)";
  private static final Pattern SAMPLER = Pattern.compile("Sampler(\\d+)");
  private static final int GL_READ_FRAMEBUFFER = 0x8CA8;
  private static final int GL_COLOR_BUFFER_BIT = 0x4000;
  private static final int GL_DEPTH_BUFFER_BIT = 0x100;
  private static final int GL_LINEAR = 0x2601;

  private static boolean blend;
  private static int srcRgb = GL11.GL_ONE, dstRgb = GL11.GL_ZERO, srcAlpha = GL11.GL_ONE, dstAlpha = GL11.GL_ZERO;
  private static boolean depthTest;
  private static boolean depthWrite = true;
  private static boolean cull;
  private static final float[] blendColor = new float[4];
  private static RenderTarget target;
  private static RenderTarget readTarget;

  private static final Map<GpuTexture, Integer> TEXTURE_IDS = new IdentityHashMap<>();
  private static final Int2ObjectOpenHashMap<GpuTexture> TEXTURES = new Int2ObjectOpenHashMap<>();
  private static final Map<GpuTexture, GpuTextureView> VIEWS = new IdentityHashMap<>();
  private static int nextTexture = 1;
  private static final Map<RenderTarget, Integer> TARGET_IDS = new WeakHashMap<>();
  private static final Int2ObjectOpenHashMap<WeakReference<RenderTarget>> TARGETS = new Int2ObjectOpenHashMap<>();
  private static int nextTarget = 1;

  private static final Map<String, Program> PROGRAMS = new HashMap<>();
  private static final Set<String> FAILED = new HashSet<>();
  private static final Set<Object> DEFAULTS = Collections.newSetFromMap(new IdentityHashMap<>());

  private static ByteBuffer vertexHost = MemoryUtil.memAlloc(48 * 64);
  private static ByteBuffer indexHost = MemoryUtil.memAlloc(4 * 96);
  private static ByteBuffer uniformHost = MemoryUtil.memAlloc(256);
  private static GpuBuffer uniforms;
  private static GpuBuffer readback;
  private static GpuTexture black;
  private static GpuTextureView blackView;

  public static void enableBlend() {
    blend = true;
  }

  public static void disableBlend() {
    blend = false;
  }

  public static void blendFuncSeparate(int srcRgb, int dstRgb, int srcAlpha, int dstAlpha) {
    VersefallVulkan.srcRgb = srcRgb;
    VersefallVulkan.dstRgb = dstRgb;
    VersefallVulkan.srcAlpha = srcAlpha;
    VersefallVulkan.dstAlpha = dstAlpha;
  }

  public static void enableDepthTest() {
    depthTest = true;
  }

  public static void disableDepthTest() {
    depthTest = false;
  }

  public static void depthMask(boolean write) {
    depthWrite = write;
  }

  public static void enableCull() {
    cull = true;
  }

  public static void disableCull() {
    cull = false;
  }

  public static void colorMaskRaw(boolean r, boolean g, boolean b, boolean a) {
  }

  public static void bindTextures(int[] units) {
  }

  public static void bindTexture(int unit, int id) {
  }

  public static void beforeDraw() {
  }

  public static void afterDraw() {
  }

  public static int track(GpuTexture texture) {
    Integer id = TEXTURE_IDS.get(texture);
    if (id != null) return id;
    TEXTURES.values().removeIf(GpuTexture::isClosed);
    TEXTURE_IDS.keySet().removeIf(GpuTexture::isClosed);
    VIEWS.entrySet().removeIf(e -> {
      if (!e.getKey().isClosed()) return false;
      e.getValue().close();
      return true;
    });
    int next = nextTexture++;
    TEXTURE_IDS.put(texture, next);
    TEXTURES.put(next, texture);
    return next;
  }

  public static int fbo(RenderTarget t) {
    Integer id = TARGET_IDS.get(t);
    if (id != null) return id;
    TARGETS.values().removeIf(ref -> ref.get() == null);
    int next = nextTarget++;
    TARGET_IDS.put(t, next);
    TARGETS.put(next, new WeakReference<>(t));
    return next;
  }

  private static RenderTarget target(int fbo) {
    WeakReference<RenderTarget> ref = TARGETS.get(fbo);
    return ref == null ? null : ref.get();
  }

  public static void bindFramebuffer(int kind, int fbo) {
    if (kind == GL_READ_FRAMEBUFFER) readTarget = target(fbo);
    else target = target(fbo);
  }

  public static void _glBindFramebuffer(int kind, int fbo) {
    if (VulkanActive.active) bindFramebuffer(kind, fbo);
    else GlStateManager._glBindFramebuffer(kind, fbo);
  }

  public static void _viewport(int x, int y, int width, int height) {
    if (!VulkanActive.active) GlStateManager._viewport(x, y, width, height);
  }

  public static void glBlendColor(float r, float g, float b, float a) {
    if (!VulkanActive.active) {
      GL14.glBlendColor(r, g, b, a);
      return;
    }
    blendColor[0] = r;
    blendColor[1] = g;
    blendColor[2] = b;
    blendColor[3] = a;
  }

  public static int[] saveState() {
    RenderTarget t = current();
    return new int[]{blend ? 1 : 0, srcRgb, dstRgb, srcAlpha, dstAlpha, depthTest ? 1 : 0, depthWrite ? 1 : 0, cull ? 1 : 0,
      target == null ? 0 : fbo(target), 0, 0, t.width, t.height};
  }

  private static RenderTarget current() {
    return target != null ? target : Minecraft.getInstance().getMainRenderTarget();
  }

  public static void glReadPixels(int x, int y, int width, int height, int format, int type, ByteBuffer pixels) {
    if (!VulkanActive.active) {
      GL11.glReadPixels(x, y, width, height, format, type, pixels);
      return;
    }
    RenderTarget from = readTarget != null ? readTarget : Minecraft.getInstance().getMainRenderTarget();
    GpuDevice device = RenderSystem.getDevice();
    long bytes = 4L * width * height;
    if (readback == null || readback.size() < bytes) {
      if (readback != null) readback.close();
      readback = device.createBuffer(() -> "Versefall readback", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, Math.max(bytes, 64L));
    }
    CommandEncoder encoder = device.createCommandEncoder();
    encoder.copyTextureToBuffer(from.getColorTexture(), readback, 0L, () -> {}, 0, x, y, width, height);
    XaeroVulkan.finish();
    try (GpuBuffer.MappedView view = encoder.mapBuffer(readback.slice(0L, bytes), true, false)) {
      MemoryUtil.memCopy(MemoryUtil.memAddress(view.data()), MemoryUtil.memAddress(pixels), Math.min(bytes, pixels.remaining()));
    }
  }

  public static void clear(RenderTarget t, float r, float g, float b, float a) {
    Versefall.bind(t);
    depthWrite = true;
    int argb = channel(a) << 24 | channel(r) << 16 | channel(g) << 8 | channel(b);
    CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
    if (t.getDepthTexture() != null) encoder.clearColorAndDepthTextures(t.getColorTexture(), argb, t.getDepthTexture(), 1.0);
    else encoder.clearColorTexture(t.getColorTexture(), argb);
  }

  private static int channel(float v) {
    return Math.round(Math.clamp(v, 0.0F, 1.0F) * 255.0F);
  }

  public static void clearAlpha(RenderTarget t, float a) {
    Versefall.bind(t);
    Map<String, float[]> values = Map.of("ColorModulator", new float[]{0.0F, 0.0F, 0.0F, a});
    Key key = new Key(false, 0, 0, 0, 0, false, false, false, ColorTargetState.WRITE_ALPHA, 0);
    drawQuad(Internal.ALPHA, key, t, values, null, null, 0.0F, 0.0F, 1.0F, 1.0F);
  }

  public static void copy(RenderTarget from, RenderTarget to, int bits, int filter) {
    boolean same = from.width == to.width && from.height == to.height;
    CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
    if ((bits & GL_COLOR_BUFFER_BIT) != 0) {
      if (same) encoder.copyTextureToTexture(from.getColorTexture(), to.getColorTexture(), 0, 0, 0, 0, 0, from.width, from.height);
      else blit(from, to, filter == GL_LINEAR, 0.0F, 0.0F, 1.0F, 1.0F);
    }
    if ((bits & GL_DEPTH_BUFFER_BIT) != 0 && from.getDepthTexture() != null && to.getDepthTexture() != null) {
      if (!same) throw new IllegalStateException("Versefall depth blit between different sizes on Vulkan");
      encoder.copyTextureToTexture(from.getDepthTexture(), to.getDepthTexture(), 0, 0, 0, 0, 0, from.width, from.height);
    }
    target = null;
  }

  public static void blitRegion(RenderTarget from, RenderTarget to, int x0, int y0, int x1, int y1, boolean linear) {
    blit(from, to, linear, (float) x0 / from.width, (float) y0 / from.height, (float) x1 / from.width, (float) y1 / from.height);
    target = null;
  }

  private static void blit(RenderTarget from, RenderTarget to, boolean linear, float u0, float v0, float u1, float v1) {
    Key key = new Key(false, 0, 0, 0, 0, false, false, false, ColorTargetState.WRITE_ALL, 0);
    GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(linear ? FilterMode.LINEAR : FilterMode.NEAREST);
    drawQuad(Internal.BLIT, key, to, Map.of(), from.getColorTextureView(), sampler, u0, v0, u1, v1);
  }

  private static void drawQuad(Program program, Key key, RenderTarget to, Map<String, float[]> values, GpuTextureView view, GpuSampler sampler,
                               float u0, float v0, float u1, float v1) {
    ByteBuffer host = vertexHost(4);
    quadVertex(host, -1.0F, -1.0F, u0, v0);
    quadVertex(host, 1.0F, -1.0F, u1, v0);
    quadVertex(host, 1.0F, 1.0F, u1, v1);
    quadVertex(host, -1.0F, 1.0F, u0, v1);
    host.flip();
    GpuTextureView[] views = program.units.length == 0 ? new GpuTextureView[0] : new GpuTextureView[]{view};
    GpuSampler[] samplers = program.units.length == 0 ? new GpuSampler[0] : new GpuSampler[]{sampler};
    submit(program, key, to, host, 4, VertexFormat.Mode.QUADS, values, views, samplers, null);
  }

  private static void quadVertex(ByteBuffer host, float x, float y, float u, float v) {
    host.putFloat(x).putFloat(y).putFloat(0.0F);
    host.putFloat(1.0F).putFloat(1.0F).putFloat(1.0F).putFloat(1.0F);
    host.putFloat(u).putFloat(v);
    host.putFloat(0.0F).putFloat(1.0F).putFloat(0.0F);
  }

  private static ByteBuffer vertexHost(int vertices) {
    int bytes = vertices * Format.STRIDE;
    if (vertexHost.capacity() < bytes) vertexHost = MemoryUtil.memRealloc(vertexHost, Math.max(bytes, vertexHost.capacity() * 2));
    return vertexHost.clear();
  }

  public static boolean load(Object shader) {
    String name = Versefall.shaderName(shader);
    if (FAILED.contains(name)) return false;
    try {
      boolean built = PROGRAMS.containsKey(name);
      if (built && DEFAULTS.contains(shader)) return true;
      JsonObject json = JsonParser.parseString(read("shaders/core/" + name + ".json")).getAsJsonObject();
      if (!built) {
        String vsh = read("shaders/core/" + path(json.get("vertex").getAsString()) + ".vsh");
        String fsh = read("shaders/core/" + path(json.get("fragment").getAsString()) + ".fsh");
        if (VulkanActive.zZeroToOne() && UNPROJECTS_DEPTH.contains(name)) {
          if (!fsh.contains(GL_DEPTH)) throw new IllegalStateException("Unsupported Versefall version, missing '" + GL_DEPTH + "'");
          fsh = fsh.replace(GL_DEPTH, ", d, 1.0)");
        }
        Program program = new Program(name, vsh, fsh);
        Key key = new Key(false, 0, 0, 0, 0, false, false, false, ColorTargetState.WRITE_ALL, 0);
        if (!RenderSystem.getDevice().precompilePipeline(program.pipeline(key)).isValid()) {
          throw new IllegalStateException("pipeline did not compile");
        }
        PROGRAMS.put(name, program);
      }
      Map<String, float[]> values = Versefall.values(shader);
      values.clear();
      if (json.has("uniforms")) {
        for (JsonElement element : json.getAsJsonArray("uniforms")) {
          JsonObject uniform = element.getAsJsonObject();
          float[] v = new float[uniform.getAsJsonArray("values").size()];
          for (int i = 0; i < v.length; i++) v[i] = uniform.getAsJsonArray("values").get(i).getAsFloat();
          values.put(uniform.get("name").getAsString(), v);
        }
      }
      DEFAULTS.add(shader);
      return true;
    } catch (Exception e) {
      FAILED.add(name);
      LOGGER.error("[Versefall] Shader {} could not be made on Vulkan", name, e);
      return false;
    }
  }

  public static void release(Object shader) {
    String name = Versefall.shaderName(shader);
    PROGRAMS.remove(name);
    FAILED.remove(name);
    DEFAULTS.remove(shader);
  }

  private static String path(String id) {
    String p = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
    return p.startsWith("core/") ? p.substring(5) : p;
  }

  private static String read(String path) throws IOException {
    Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath("spotify_mod", path));
    if (resource.isEmpty()) throw new IOException("spotify_mod:" + path);
    try (InputStream in = resource.get().open()) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  public static void draw(Object mesh) {
    Versefall.flush(mesh);
    try {
      int vertices = Versefall.vertices(mesh);
      Object shader = Versefall.currentShader();
      if (vertices == 0 || shader == null || !Versefall.ready(shader)) return;
      Program program = PROGRAMS.get(Versefall.shaderName(shader));
      if (program == null) return;
      if (Versefall.guiMode()) {
        int[] saved = saveState();
        if (Versefall.drawCollectedGuiUnder(mesh)) Versefall.restoreState(saved);
      }

      Map<String, float[]> values = Versefall.values(shader);
      float[] color = Versefall.color();
      values.put("ColorModulator", new float[]{color[0], color[1], color[2], color[3]});
      values.put("ProjMat", Versefall.projection().get(new float[16]));
      values.put("ModelViewMat", Versefall.modelView().get(new float[16]));
      RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
      values.put("ScreenSize", new float[]{main.width, main.height});

      GpuTextureView[] views = new GpuTextureView[program.units.length];
      GpuSampler[] samplers = new GpuSampler[program.units.length];
      int[] textures = Versefall.textures();
      Map<Integer, Integer> sampling = Versefall.sampling();
      for (int i = 0; i < program.units.length; i++) {
        int id = textures[program.units[i]];
        GpuTexture texture = TEXTURES.get(id);
        if (texture == null || texture.isClosed()) continue;
        views[i] = VIEWS.computeIfAbsent(texture, RenderSystem.getDevice()::createTextureView);
        int mode = sampling.getOrDefault(id, 0);
        AddressMode address = (mode & 2) != 0 ? AddressMode.REPEAT : AddressMode.CLAMP_TO_EDGE;
        FilterMode filter = (mode & 1) != 0 ? FilterMode.LINEAR : FilterMode.NEAREST;
        samplers[i] = RenderSystem.getSamplerCache().getSampler(address, address, filter, filter, false);
      }

      boolean constant = isConstant(srcRgb) || isConstant(dstRgb) || isConstant(srcAlpha) || isConstant(dstAlpha);
      Key key = new Key(blend, srcRgb, dstRgb, srcAlpha, dstAlpha, depthTest, depthTest && depthWrite, cull, ColorTargetState.WRITE_ALL,
        blend && constant ? channel(blendColor[0]) << 24 | channel(blendColor[1]) << 16 | channel(blendColor[2]) << 8 | channel(blendColor[3]) : 0);
      FloatBuffer data = Versefall.data();
      data.flip();
      ByteBuffer bytes = MemoryUtil.memByteBuffer(MemoryUtil.memAddress(data), data.remaining() * 4);
      ArrayDeque<int[]> clips = Versefall.guiClips();
      submit(program, key, current(), bytes, vertices, Versefall.mode(mesh), values, views, samplers, clips.isEmpty() ? null : clips.peek());
    } finally {
      Versefall.discard(mesh);
    }
  }

  private static boolean isConstant(int factor) {
    return factor >= 0x8001 && factor <= 0x8004;
  }

  private static void submit(Program program, Key key, RenderTarget to, ByteBuffer vertices, int count, VertexFormat.Mode mode,
                             Map<String, float[]> values, GpuTextureView[] views, GpuSampler[] samplers, int[] scissor) {
    int indices = indices(mode, count);
    if (indices == 0) return;
    GpuDevice device = RenderSystem.getDevice();
    CommandEncoder encoder = device.createCommandEncoder();
    GpuBuffer vertexBuffer = Format.FORMAT.uploadImmediateVertexBuffer(vertices);
    GpuBuffer indexBuffer = Format.FORMAT.uploadImmediateIndexBuffer(indexHost);
    if (program.size > 0) {
      if (uniforms == null || uniforms.size() < program.size) {
        if (uniforms != null) uniforms.close();
        uniforms = device.createBuffer(() -> "Versefall uniforms", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, Math.max(256L, program.size));
      }
      encoder.writeToBuffer(uniforms.slice(0L, program.size), program.write(values));
    }
    for (int i = 0; i < program.units.length; i++) {
      if (views[i] != null && !views[i].isClosed()) continue;
      views[i] = black();
      samplers[i] = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    }
    RenderPipeline pipeline = program.pipeline(key);
    GpuTextureView depth = to.useDepth ? to.getDepthTextureView() : null;
    try (RenderPass pass = encoder.createRenderPass(() -> "Versefall " + program.name, to.getColorTextureView(), OptionalInt.empty(), depth, OptionalDouble.empty())) {
      pass.setPipeline(pipeline);
      if (scissor != null) pass.enableScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
      pass.setVertexBuffer(0, vertexBuffer);
      pass.setIndexBuffer(indexBuffer, VertexFormat.IndexType.INT);
      if (program.size > 0) pass.setUniform(BLOCK, uniforms.slice(0L, program.size));
      for (int i = 0; i < program.units.length; i++) {
        pass.bindTexture("Sampler" + program.units[i], views[i], samplers[i]);
      }
      pass.drawIndexed(0, 0, indices, 1);
    }
  }

  private static GpuTextureView black() {
    if (blackView == null) {
      GpuDevice device = RenderSystem.getDevice();
      black = device.createTexture("Versefall unbound texture",
        GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT, TextureFormat.RGBA8, 1, 1, 1, 1);
      device.createCommandEncoder().clearColorTexture(black, 0xFF000000);
      blackView = device.createTextureView(black);
    }
    return blackView;
  }

  private static int indices(VertexFormat.Mode mode, int count) {
    int indices = switch (mode) {
      case QUADS -> count / 4 * 6;
      case TRIANGLES -> count / 3 * 3;
      case TRIANGLE_STRIP, TRIANGLE_FAN -> Math.max(0, count - 2) * 3;
      default -> 0;
    };
    if (indexHost.capacity() < indices * 4) indexHost = MemoryUtil.memRealloc(indexHost, Math.max(indices * 4, indexHost.capacity() * 2));
    ByteBuffer out = indexHost.clear();
    switch (mode) {
      case QUADS -> {
        for (int b = 0; b + 3 < count; b += 4) out.putInt(b).putInt(b + 1).putInt(b + 2).putInt(b + 2).putInt(b + 3).putInt(b);
      }
      case TRIANGLES -> {
        for (int i = 0; i < indices; i++) out.putInt(i);
      }
      case TRIANGLE_STRIP -> {
        for (int i = 0; i + 2 < count; i++) {
          if ((i & 1) == 0) out.putInt(i).putInt(i + 1).putInt(i + 2);
          else out.putInt(i + 1).putInt(i).putInt(i + 2);
        }
      }
      case TRIANGLE_FAN -> {
        for (int i = 1; i + 1 < count; i++) out.putInt(0).putInt(i).putInt(i + 1);
      }
      default -> {
      }
    }
    out.flip();
    return indices;
  }

  private record Key(boolean blend, int srcRgb, int dstRgb, int srcAlpha, int dstAlpha, boolean depthTest, boolean depthWrite, boolean cull,
                     int writeMask, int blendColor) {
  }

  private record Uniform(String name, String type, int offset, int floats) {
  }

  private static final class Program {
    final String name;
    final Identifier id;
    final List<Uniform> uniforms = new ArrayList<>();
    final int size;
    final int[] units;
    final Map<Key, RenderPipeline> pipelines = new HashMap<>();

    Program(String name, String vsh, String fsh) {
      this.name = name;
      this.id = Identifier.fromNamespaceAndPath("polydium", "versefall/" + name);
      Map<String, String> loose = new LinkedHashMap<>();
      List<Integer> units = new ArrayList<>();
      collect(vsh, loose, units);
      collect(fsh, loose, units);
      int offset = 0;
      StringBuilder block = new StringBuilder();
      for (Map.Entry<String, String> e : loose.entrySet()) {
        int[] layout = switch (e.getValue()) {
          case "float" -> new int[]{4, 4, 1};
          case "vec2" -> new int[]{8, 8, 2};
          case "vec3" -> new int[]{16, 12, 3};
          case "vec4" -> new int[]{16, 16, 4};
          case "mat4" -> new int[]{16, 64, 16};
          default -> throw new IllegalStateException("Unsupported uniform type " + e.getValue() + " " + e.getKey());
        };
        offset = (offset + layout[0] - 1) / layout[0] * layout[0];
        this.uniforms.add(new Uniform(e.getKey(), e.getValue(), offset, layout[2]));
        offset += layout[1];
        block.append("    ").append(e.getValue()).append(' ').append(e.getKey()).append(";\n");
      }
      this.size = (offset + 15) / 16 * 16;
      this.units = units.stream().mapToInt(Integer::intValue).toArray();
      String header = this.size == 0 ? "" : "layout(std140) uniform " + BLOCK + " {\n" + block + "};\n";
      SOURCES.put(this.id.getPath() + ".vsh", rewrite(vsh, header));
      SOURCES.put(this.id.getPath() + ".fsh", rewrite(fsh, header));
    }

    private static void collect(String source, Map<String, String> loose, List<Integer> units) {
      Matcher m = UNIFORM.matcher(source);
      while (m.find()) {
        if (m.group(1).startsWith("sampler")) {
          Matcher unit = SAMPLER.matcher(m.group(2));
          if (!unit.matches()) throw new IllegalStateException("Unsupported sampler " + m.group(2));
          int u = Integer.parseInt(unit.group(1));
          if (!units.contains(u)) units.add(u);
        } else {
          loose.putIfAbsent(m.group(2), m.group(1));
        }
      }
    }

    private static String rewrite(String source, String header) {
      Matcher m = UNIFORM.matcher(source);
      StringBuilder out = new StringBuilder();
      while (m.find()) m.appendReplacement(out, m.group(1).startsWith("sampler") ? "$0" : "");
      m.appendTail(out);
      String body = out.toString();
      int version = body.indexOf("#version");
      int insert = version < 0 ? 0 : body.indexOf('\n', version) + 1;
      return body.substring(0, insert) + header + body.substring(insert);
    }

    ByteBuffer write(Map<String, float[]> values) {
      if (uniformHost.capacity() < this.size) uniformHost = MemoryUtil.memRealloc(uniformHost, this.size);
      ByteBuffer out = uniformHost.clear();
      MemoryUtil.memSet(out, 0);
      for (Uniform u : this.uniforms) {
        float[] v = values.get(u.name());
        if (v == null) continue;
        for (int i = 0; i < Math.min(u.floats(), v.length); i++) out.putFloat(u.offset() + i * 4, v[i]);
      }
      return out.limit(this.size);
    }

    RenderPipeline pipeline(Key key) {
      return this.pipelines.computeIfAbsent(key, k -> {
        RenderPipeline.Builder builder = RenderPipeline.builder()
          .withLocation(Identifier.fromNamespaceAndPath("polydium", "pipeline/versefall/" + this.name + "/" + Integer.toHexString(k.hashCode())))
          .withVertexShader(this.id)
          .withFragmentShader(this.id)
          .withCull(k.cull())
          .withVertexFormat(Format.FORMAT, VertexFormat.Mode.TRIANGLES);
        if (this.size > 0) builder.withUniform(BLOCK, UniformType.UNIFORM_BUFFER);
        for (int unit : this.units) builder.withSampler("Sampler" + unit);
        VulkanRenderPipeline.withDepth(builder, k.depthTest() ? new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, k.depthWrite(), 0.0F, 0.0F) : null);
        Optional<BlendFunction> blend = k.blend()
          ? Optional.of(new BlendFunction(source(k.srcRgb()), dest(k.dstRgb()), source(k.srcAlpha()), dest(k.dstAlpha())))
          : Optional.empty();
        RenderPipeline pipeline = VulkanRenderPipeline.withColor(builder, new ColorTargetState(blend, k.writeMask())).build();
        if (k.blendColor() != 0) {
          int c = k.blendColor();
          VulkanActive.BLEND_CONSTANTS.put(pipeline, new float[]{(c >>> 24) / 255.0F, (c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F});
        }
        return pipeline;
      });
    }
  }

  private static String factor(int gl) {
    return switch (gl) {
      case GL11.GL_ZERO -> "ZERO";
      case GL11.GL_ONE -> "ONE";
      case GL11.GL_SRC_COLOR -> "SRC_COLOR";
      case GL11.GL_ONE_MINUS_SRC_COLOR -> "ONE_MINUS_SRC_COLOR";
      case GL11.GL_SRC_ALPHA -> "SRC_ALPHA";
      case GL11.GL_ONE_MINUS_SRC_ALPHA -> "ONE_MINUS_SRC_ALPHA";
      case GL11.GL_DST_ALPHA -> "DST_ALPHA";
      case GL11.GL_ONE_MINUS_DST_ALPHA -> "ONE_MINUS_DST_ALPHA";
      case GL11.GL_DST_COLOR -> "DST_COLOR";
      case GL11.GL_ONE_MINUS_DST_COLOR -> "ONE_MINUS_DST_COLOR";
      case GL11.GL_SRC_ALPHA_SATURATE -> "SRC_ALPHA_SATURATE";
      case GL14.GL_CONSTANT_COLOR -> "CONSTANT_COLOR";
      case GL14.GL_ONE_MINUS_CONSTANT_COLOR -> "ONE_MINUS_CONSTANT_COLOR";
      case GL14.GL_CONSTANT_ALPHA -> "CONSTANT_ALPHA";
      case GL14.GL_ONE_MINUS_CONSTANT_ALPHA -> "ONE_MINUS_CONSTANT_ALPHA";
      default -> throw new IllegalStateException("Unknown blend factor " + gl);
    };
  }

  private static SourceFactor source(int gl) {
    return SourceFactor.valueOf(factor(gl));
  }

  private static DestFactor dest(int gl) {
    return DestFactor.valueOf(factor(gl));
  }

  private static final class Format {
    static final int STRIDE = 48;
    static final VertexFormat FORMAT = VertexFormat.builder()
      .add("Position", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 3))
      .add("Color", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 4))
      .add("UV0", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 2))
      .add("Normal", VulkanConst.vertexElement(VertexFormatElement.Type.FLOAT, 3))
      .build();
  }

  private static final class Internal {
    private static final String QUAD = """
      #version 150
      in vec3 Position;
      in vec2 UV0;
      out vec2 texCoord0;
      void main() {
          gl_Position = vec4(Position.xy, 0.0, 1.0);
          texCoord0 = UV0;
      }
      """;
    static final Program BLIT = new Program("blit", QUAD, """
      #version 150
      uniform sampler2D Sampler0;
      in vec2 texCoord0;
      out vec4 fragColor;
      void main() {
          fragColor = texture(Sampler0, texCoord0);
      }
      """);
    static final Program ALPHA = new Program("clear_alpha", QUAD, """
      #version 150
      uniform vec4 ColorModulator;
      in vec2 texCoord0;
      out vec4 fragColor;
      void main() {
          fragColor = ColorModulator;
      }
      """);
  }

  private static final class Versefall {
    private static final MethodHandle BIND, RESTORE_STATE, GUI_MODE, TEXTURES, SAMPLING, GUI_CLIPS, PROJECTION, MODEL_VIEW, COLOR;
    private static final MethodHandle SHADER_NAME, SHADER_VALUES, SHADER_CURRENT, SHADER_READY;
    private static final MethodHandle MESH_FLUSH, MESH_DISCARD, MESH_MODE, MESH_VERTICES, MESH_DATA, MESH_MIN_X, MESH_MIN_Y, MESH_MAX_X, MESH_MAX_Y;
    private static final MethodHandle DRAW_GUI_UNDER;

    static {
      try {
        Class<?> gpu = Class.forName("com.spotifyclient.compat.Gpu");
        Class<?> shader = Class.forName("com.spotifyclient.compat.Shader");
        Class<?> mesh = Class.forName("com.spotifyclient.compat.Mesh");
        Class<?> compat = Class.forName("com.spotifyclient.compat.Compat");
        MethodHandles.Lookup gpuLookup = MethodHandles.privateLookupIn(gpu, MethodHandles.lookup());
        MethodHandles.Lookup shaderLookup = MethodHandles.privateLookupIn(shader, MethodHandles.lookup());
        MethodHandles.Lookup meshLookup = MethodHandles.privateLookupIn(mesh, MethodHandles.lookup());
        BIND = gpuLookup.unreflect(gpu.getDeclaredMethod("bind", RenderTarget.class));
        RESTORE_STATE = gpuLookup.unreflect(gpu.getDeclaredMethod("restoreState", int[].class));
        GUI_MODE = getter(gpuLookup, gpu, "guiMode");
        TEXTURES = getter(gpuLookup, gpu, "textures");
        SAMPLING = getter(gpuLookup, gpu, "sampling");
        GUI_CLIPS = getter(gpuLookup, gpu, "guiClips");
        PROJECTION = getter(gpuLookup, gpu, "projection");
        MODEL_VIEW = getter(gpuLookup, gpu, "modelView");
        COLOR = getter(gpuLookup, gpu, "color");
        SHADER_NAME = getter(shaderLookup, shader, "name");
        SHADER_VALUES = getter(shaderLookup, shader, "values");
        SHADER_CURRENT = getter(shaderLookup, shader, "current");
        SHADER_READY = shaderLookup.unreflect(shader.getDeclaredMethod("ready"));
        MESH_FLUSH = meshLookup.unreflect(mesh.getDeclaredMethod("flush"));
        MESH_DISCARD = meshLookup.unreflect(mesh.getDeclaredMethod("discard"));
        MESH_MODE = getter(meshLookup, mesh, "mode");
        MESH_VERTICES = getter(meshLookup, mesh, "vertices");
        MESH_DATA = getter(meshLookup, mesh, "data");
        MESH_MIN_X = getter(meshLookup, mesh, "minX");
        MESH_MIN_Y = getter(meshLookup, mesh, "minY");
        MESH_MAX_X = getter(meshLookup, mesh, "maxX");
        MESH_MAX_Y = getter(meshLookup, mesh, "maxY");
        DRAW_GUI_UNDER = MethodHandles.privateLookupIn(compat, MethodHandles.lookup())
          .unreflect(compat.getDeclaredMethod("drawCollectedGuiUnder", float.class, float.class, float.class, float.class));
      } catch (ReflectiveOperationException e) {
        throw new IllegalStateException("Unsupported Versefall version for Vulkan", e);
      }
    }

    private static MethodHandle getter(MethodHandles.Lookup lookup, Class<?> owner, String name) throws ReflectiveOperationException {
      Field field = owner.getDeclaredField(name);
      return lookup.unreflectGetter(field);
    }

    private static Object call(MethodHandle handle, Object... args) {
      try {
        return handle.invokeWithArguments(args);
      } catch (RuntimeException | Error e) {
        throw e;
      } catch (Throwable t) {
        throw new IllegalStateException(t);
      }
    }

    static void bind(RenderTarget t) {
      call(BIND, t);
    }

    static void restoreState(int[] state) {
      call(RESTORE_STATE, (Object) state);
    }

    static boolean guiMode() {
      return (boolean) call(GUI_MODE);
    }

    static int[] textures() {
      return (int[]) call(TEXTURES);
    }

    @SuppressWarnings("unchecked")
    static Map<Integer, Integer> sampling() {
      return (Map<Integer, Integer>) call(SAMPLING);
    }

    @SuppressWarnings("unchecked")
    static ArrayDeque<int[]> guiClips() {
      return (ArrayDeque<int[]>) call(GUI_CLIPS);
    }

    static Matrix4f projection() {
      return (Matrix4f) call(PROJECTION);
    }

    static Matrix4f modelView() {
      return (Matrix4f) call(MODEL_VIEW);
    }

    static float[] color() {
      return (float[]) call(COLOR);
    }

    static String shaderName(Object shader) {
      return (String) call(SHADER_NAME, shader);
    }

    @SuppressWarnings("unchecked")
    static Map<String, float[]> values(Object shader) {
      return (Map<String, float[]>) call(SHADER_VALUES, shader);
    }

    static Object currentShader() {
      return call(SHADER_CURRENT);
    }

    static boolean ready(Object shader) {
      return (boolean) call(SHADER_READY, shader);
    }

    static void flush(Object mesh) {
      call(MESH_FLUSH, mesh);
    }

    static void discard(Object mesh) {
      call(MESH_DISCARD, mesh);
    }

    static VertexFormat.Mode mode(Object mesh) {
      return (VertexFormat.Mode) call(MESH_MODE, mesh);
    }

    static int vertices(Object mesh) {
      return (int) call(MESH_VERTICES, mesh);
    }

    static FloatBuffer data() {
      return (FloatBuffer) call(MESH_DATA);
    }

    static boolean drawCollectedGuiUnder(Object mesh) {
      return (boolean) call(DRAW_GUI_UNDER, call(MESH_MIN_X, mesh), call(MESH_MIN_Y, mesh), call(MESH_MAX_X, mesh), call(MESH_MAX_Y, mesh));
    }
  }
  *///?}
}
