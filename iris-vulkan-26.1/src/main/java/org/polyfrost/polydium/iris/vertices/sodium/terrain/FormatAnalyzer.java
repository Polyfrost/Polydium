package org.polyfrost.polydium.iris.vertices.sodium.terrain;

import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import it.unimi.dsi.fastutil.bytes.Byte2ObjectMap;
import it.unimi.dsi.fastutil.bytes.Byte2ObjectOpenHashMap;
import net.caffeinemc.mods.sodium.client.gl.attribute.GlVertexFormat;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderBindingPoints;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkMeshFormats;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.ChunkVertexType;
import net.caffeinemc.mods.sodium.client.render.chunk.vertex.format.impl.DefaultChunkMeshAttributes;
import org.polyfrost.polydium.iris.vertices.IrisVertexFormats;
import org.polyfrost.polydium.vulkan.VulkanConst;

public class FormatAnalyzer {
	private static final Byte2ObjectMap<ChunkVertexType> classMap = new Byte2ObjectOpenHashMap<>();
	// Vertex elements are matched by identity, so every attribute of one format needs its own registered element.
	private static final VertexFormatElement POSITION = VulkanConst.vertexElement(VertexFormatElement.Type.UINT, 2);
	private static final VertexFormatElement TEXTURE = VulkanConst.vertexElement(VertexFormatElement.Type.USHORT, 2);
	private static final VertexFormatElement LIGHT_AND_DATA = VulkanConst.vertexElement(VertexFormatElement.Type.UBYTE, 4);
	private static final VertexFormatElement BLOCK_ID = VulkanConst.vertexElement(VertexFormatElement.Type.UINT, 1);
	private static final VertexFormatElement NORMAL = VulkanConst.vertexElement(VertexFormatElement.Type.UINT, 1);
	private static final VertexFormatElement MID_TEX_COORD = VulkanConst.vertexElement(VertexFormatElement.Type.USHORT, 2);

	static {
		classMap.put((byte) 0, ChunkMeshFormats.COMPACT);
	}

	public static ChunkVertexType createFormat(boolean blockId, boolean normal, boolean midUV, boolean midBlock) {
		byte key = 0;
		if (blockId) {
			key |= 1;
		}
		if (normal) {
			key |= 2;
		}
		if (midUV) {
			key |= 4;
		}

		if (midBlock) {
			key |= 8;
		}

		if (classMap.containsKey(key)) {
			return classMap.get(key);
		}

		int offset = 20; // Normal Sodium stuff

		int blockIdOffset, normalOffset, midUvOffset, midBlockOffset;

		if (blockId) {
			blockIdOffset = offset;
			offset += 4;
		} else {
			blockIdOffset = 0;
		}

		if (normal) {
			normalOffset = offset;
			offset += 4;
		} else {
			normalOffset = 0;
		}

		if (midUV) {
			midUvOffset = offset;
			offset += 4;
		} else {
			midUvOffset = 0;
		}

		if (midBlock) {
			midBlockOffset = offset;
			offset += 4;
		} else {
			midBlockOffset = 0;
		}

		GlVertexFormat.Builder VERTEX_FORMAT = GlVertexFormat.builder(offset)
			.addElement(DefaultChunkMeshAttributes.POSITION, ChunkShaderBindingPoints.ATTRIBUTE_POSITION, 0)
			.addElement(DefaultChunkMeshAttributes.COLOR, ChunkShaderBindingPoints.ATTRIBUTE_COLOR, 8)
			.addElement(DefaultChunkMeshAttributes.TEXTURE, ChunkShaderBindingPoints.ATTRIBUTE_TEXTURE, 12)
			.addElement(DefaultChunkMeshAttributes.LIGHT_MATERIAL_INDEX, ChunkShaderBindingPoints.ATTRIBUTE_LIGHT_MATERIAL_INDEX, 16);
		VertexFormat.Builder vulkanFormat = VertexFormat.builder().add("a_Position", POSITION).add("a_Color", VertexFormatElement.COLOR)
			.add("a_TexCoord", TEXTURE).add("a_LightAndData", LIGHT_AND_DATA);

		if (blockId) {
			VERTEX_FORMAT.addElement(IrisChunkMeshAttributes.BLOCK_ID, 11, blockIdOffset);
			vulkanFormat.add("mc_Entity", BLOCK_ID);
		}

		if (normal) {
			VERTEX_FORMAT.addElement(IrisChunkMeshAttributes.NORMAL, 10, normalOffset);
			vulkanFormat.add("iris_Normal", NORMAL);
		}

		if (midUV) {
			VERTEX_FORMAT.addElement(IrisChunkMeshAttributes.MID_TEX_COORD, 12, midUvOffset);
			vulkanFormat.add("mc_midTexCoord", MID_TEX_COORD);
		}

		if (midBlock) {
			VERTEX_FORMAT.addElement(IrisChunkMeshAttributes.MID_BLOCK, 14, midBlockOffset);
			vulkanFormat.add("at_midBlock", IrisVertexFormats.TANGENT_ELEMENT);
		}

		return classMap.computeIfAbsent(key,
			k -> new XHFPModelVertexType(VERTEX_FORMAT.build(), vulkanFormat.build(), blockIdOffset, normalOffset, midUvOffset, midBlockOffset));
	}
}
