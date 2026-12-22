package org.polyfrost.polydium.client.perf;

//? if sodium && >= 26.3 {
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import net.caffeinemc.mods.sodium.api.util.ColorARGB;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexEncoder;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;

public final class SmallTerrainVertexType implements ChunkVertexType {
    public static final VertexFormat FORMAT = VertexFormat.builder(0)
            .addAttribute(SmallTerrainVertex.POSITION_LIGHT, GpuFormat.RGBA16_UINT)
            .addAttribute(SmallTerrainVertex.COLOR_SECTION, GpuFormat.RGBA8_UINT)
            .addAttribute(SmallTerrainVertex.TEX_COORD, GpuFormat.RG16_UINT)
            .build();
    public static final SmallTerrainVertexType INSTANCE = new SmallTerrainVertexType();

    private SmallTerrainVertexType() {
    }

    public static ChunkVertexType select(ChunkVertexType type) {
        return SmallTerrainVertex.active() && type == ChunkMeshFormats.COMPACT ? INSTANCE : type;
    }

    @Override
    public VertexFormat getVertexFormat() {
        return FORMAT;
    }

    @Override
    public ChunkVertexEncoder getEncoder() {
        return SmallTerrainVertexType::write;
    }

    private static long write(long address, int materialBits, ChunkVertexEncoder.Vertex[] vertices, int section) {
        float centerU = (vertices[0].u + vertices[1].u + vertices[2].u + vertices[3].u) * 0.25F;
        float centerV = (vertices[0].v + vertices[1].v + vertices[2].v + vertices[3].v) * 0.25F;

        for (int i = 0; i < 4; i++) {
            ChunkVertexEncoder.Vertex vertex = vertices[i];

            SmallTerrainVertex.write(address, vertex.x, vertex.y, vertex.z, ColorARGB.mulRGB(vertex.color, vertex.ao), section,
                    SmallTerrainVertex.texture(centerU, vertex.u), SmallTerrainVertex.texture(centerV, vertex.v), SmallTerrainVertex.light(vertex.light));
            address += SmallTerrainVertex.STRIDE;
        }

        return address;
    }
}
//?}
