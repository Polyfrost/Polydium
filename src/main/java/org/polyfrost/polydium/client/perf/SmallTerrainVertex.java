package org.polyfrost.polydium.client.perf;

import org.polyfrost.polydium.client.PolydiumToggles;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.system.MemoryUtil;

import java.util.Set;
import java.util.stream.Stream;

/**
 * A 16 byte form of Sodium's 20 byte terrain vertex.
 * <pre>
 *  0  u16 x, y, z   1/2048 block steps from -8
 *  6  u8  block light, sky light
 *  8  u8  red, green, blue, section
 * 12  u16 u, v      as Sodium writes them
 * </pre>
 * It has no alpha and no material bits.
 */
public final class SmallTerrainVertex {
    public static final int STRIDE = 16;
    public static final String DEFINE = "POLYDIUM_SMALL_VERTEX";
    public static final String POSITION_LIGHT = "a_PolydiumPositionLight";
    public static final String COLOR_SECTION = "a_PolydiumColorSection";
    public static final String TEX_COORD = "a_PolydiumTexCoord";

    public static final int HOOK_FORMAT = 1;
    public static final int HOOK_CHUNK_RENDERER = 1 << 1;
    public static final int HOOK_CHUNK_BUILDER = 1 << 2;
    public static final int HOOK_INIT = 1 << 3;
    public static final int HOOK_BINDING = 1 << 4;
    public static final int HOOK_PROGRAMS = 1 << 5;
    public static final int HOOK_SWITCH = 1 << 6;
    //? if >= 26.4 {
    private static final int ALL_HOOKS = HOOK_FORMAT | HOOK_CHUNK_RENDERER | HOOK_CHUNK_BUILDER | HOOK_INIT | HOOK_SWITCH | HOOK_BINDING;
    //?} else
    //private static final int ALL_HOOKS = HOOK_FORMAT | HOOK_CHUNK_RENDERER | HOOK_CHUNK_BUILDER | HOOK_INIT | HOOK_SWITCH | HOOK_BINDING | HOOK_PROGRAMS;

    // Fixed for the session: terrain passes share planes, so all of them must compute depth the same way
    private static final boolean GROUP_TRANSFORM = PolydiumToggles.groupedTerrainTransform;

    private static final float ORIGIN = 8F;
    private static final float STEPS_PER_BLOCK = 2048F;
    private static final int MAX_POSITION = 0xFFFF;
    private static final int STEPS_PER_PIXEL = 128;
    private static final float ON_PLANE = 1F / 32F;

    private static final String INCLUDE = "#include <sodium:chunk_vertex.glsl>";
    // String.hashCode of Sodium's own files, in 0.9.2, 0.9.3 and 0.9.4. A resource pack may replace either file.
    private static final Set<Integer> VERTEX_HASHES = Set.of(-315749768, 353002700, -925457216);
    private static final Set<Integer> INCLUDE_HASHES = Set.of(-928543707, 1767069808);
    private static final String DECODE = "#ifdef " + DEFINE + """

            vec3 _vert_position;
            vec2 _vert_tex_diffuse_coord;
            vec2 _vert_tex_diffuse_coord_bias;
            vec2 _vert_tex_light_coord;
            vec4 _vert_color;
            uint _draw_id;

            layout(location = 0) in uvec4 a_PolydiumPositionLight;
            layout(location = 1) in uvec4 a_PolydiumColorSection;
            layout(location = 2) in uvec2 a_PolydiumTexCoord;

            void _vert_init() {
                _vert_position = vec3(a_PolydiumPositionLight.xyz) * (1.0 / 2048.0) - 8.0;
                _vert_tex_light_coord = vec2(a_PolydiumPositionLight.w & 0xFFu, a_PolydiumPositionLight.w >> 8u) / 256.0;
                _vert_color = vec4(vec3(a_PolydiumColorSection.rgb) / 255.0, 1.0);
                _draw_id = a_PolydiumColorSection.a;
                _vert_tex_diffuse_coord = vec2(a_PolydiumTexCoord & 0x7FFFu) / 32768.0;
                _vert_tex_diffuse_coord_bias = mix(vec2(-1.0), vec2(1.0), bvec2(a_PolydiumTexCoord >> 15u));
            }
            #else
            """ + INCLUDE + "\n#endif";

    private static final String TRANSFORM = "gl_Position = u_ProjectionMatrix * u_ModelViewMatrix * vec4(position, 1.0);";
    private static final String GROUPED_TRANSFORM = "gl_Position = u_ProjectionMatrix * (u_ModelViewMatrix * vec4(position, 1.0));";

    private static volatile boolean vertexSource;
    private static volatile boolean includeSource;
    private static volatile boolean sourcesReady;
    private static volatile boolean translucentVertex;
    private static volatile boolean active;
    private static int hooks;

    private SmallTerrainVertex() {
    }

    /** The format of the current section renderer. It changes only when that renderer is rebuilt. */
    public static boolean active() {
        return active;
    }

    /**
     * Records that a hook ran. The first renderer always uses Sodium's format, and the small one is used only after every
     * hook it needs has run there. A hook that did not apply leaves the feature off.
     */
    public static void hooked(int hook) {
        hooks |= hook;
    }

    public static boolean stale() {
        hooked(HOOK_SWITCH);
        return active != wanted();
    }

    public static void beginRenderer() {
        hooked(HOOK_INIT);
        active = wanted();
    }

    private static boolean enabled() {
        //? if >= 26.3 {
        return PolydiumToggles.smallTerrainVertices;
        //?} else
        //return false;
    }

    private static boolean wanted() {
        return enabled() && sourcesReady && !translucentVertex && hooks == ALL_HOOKS && !IrisShaders.packInUse() && !OtherMods.PRESENT;
    }

    public static String patchVertexSource(String source) {
        vertexSource = enabled() && VERTEX_HASHES.contains(source.hashCode());
        return vertexSource ? withSmallDecode(source) : source;
    }

    public static void checkInclude(String source) {
        includeSource = INCLUDE_HASHES.contains(source.hashCode());
    }

    public static void sourcesApplied() {
        sourcesReady = vertexSource && includeSource;
    }

    public static String withSmallDecode(String source) {
        return source.replace(INCLUDE, DECODE);
    }

    /** Sodium Extra looks for the original line, and terrain breaks if only its fragment half applies. */
    public static String patchTransform(String source) {
        if (!GROUP_TRANSFORM || OtherMods.SODIUM_EXTRA && !source.contains("v_PlanarDistance"))
            return source;

        return groupTransform(source);
    }

    public static String groupTransform(String source) {
        return source.replace(TRANSFORM, GROUPED_TRANSFORM);
    }

    public static void write(long address, float x, float y, float z, int color, int section, int u, int v, int light) {
        if (color >>> 24 != 0xFF)
            translucentVertex = true;

        MemoryUtil.memPutInt(address, position(x) | position(y) << 16);
        MemoryUtil.memPutInt(address + 4, position(z) | light << 16);
        MemoryUtil.memPutInt(address + 8, color & 0xFFFFFF | section << 24);
        MemoryUtil.memPutInt(address + 12, u | v << 16);
    }

    /**
     * Rounds to the nearest step. A position just off a model pixel plane stays one step off it, so vanilla's 0.001 and
     * 0.002 pixel layer offsets do not collapse onto the plane.
     */
    public static int position(float block) {
        float steps = (block + ORIGIN) * STEPS_PER_BLOCK;
        int nearest = Math.round(steps);

        if (nearest % STEPS_PER_PIXEL == 0) {
            float offset = steps - nearest;

            if (offset > ON_PLANE)
                nearest++;
            else if (offset < -ON_PLANE)
                nearest--;
        }

        return Math.max(0, Math.min(nearest, MAX_POSITION));
    }

    public static float block(int position) {
        return position / STEPS_PER_BLOCK - ORIGIN;
    }

    /** Sodium's encoding: 15 bits, and a top bit that says which way the quad's centre lies. */
    public static int texture(float center, float coordinate) {
        boolean towardsPositive = coordinate < center;
        int quantized = Math.round(coordinate * 32768F) + (towardsPositive ? 1 : -1);

        return quantized & 0x7FFF | (towardsPositive ? 0 : 0x8000);
    }

    /** Sodium's encoding: block light in the low byte, sky light in the high one. */
    public static int light(int packed) {
        return lightLevel(packed & 0xFF) | lightLevel(packed >>> 16 & 0xFF) << 8;
    }

    private static int lightLevel(int level) {
        return Math.min(level + 8, 248);
    }

    private static final class OtherMods {
        static final boolean SODIUM_EXTRA = FabricLoader.getInstance().isModLoaded("sodium-extra");
        // They replace Sodium's terrain pipelines, or keep ones that were built for the 20 byte format
        static final boolean PRESENT = Stream.of(
                //? if < 26.4
                //"polyplus",
                "nvidium", "vitrail", "sulkan"
        ).anyMatch(FabricLoader.getInstance()::isModLoaded);
    }
}
