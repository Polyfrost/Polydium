package org.polyfrost.polydium.vulkan.glsl;

import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class SpirvReflection {
  static final int DECORATION_LOCATION = 30;
  static final int DECORATION_BINDING = 33;

  static final int BASETYPE_UNKNOWN = 0;
  static final int BASETYPE_BOOLEAN = 2;
  static final int BASETYPE_STRUCT = 15;

  private static final int MAGIC = 0x07230203;
  private static final int HEADER_WORDS = 5;

  private static final int OP_NAME = 5;
  private static final int OP_ENTRY_POINT = 15;
  private static final int OP_TYPE_BOOL = 20;
  private static final int OP_TYPE_INT = 21;
  private static final int OP_TYPE_FLOAT = 22;
  private static final int OP_TYPE_VECTOR = 23;
  private static final int OP_TYPE_MATRIX = 24;
  private static final int OP_TYPE_IMAGE = 25;
  private static final int OP_TYPE_SAMPLED_IMAGE = 27;
  private static final int OP_TYPE_ARRAY = 28;
  private static final int OP_TYPE_RUNTIME_ARRAY = 29;
  private static final int OP_TYPE_STRUCT = 30;
  private static final int OP_TYPE_POINTER = 32;
  private static final int OP_VARIABLE = 59;
  private static final int OP_DECORATE = 71;
  private static final int OP_MEMBER_DECORATE = 72;

  private static final int DECORATION_BLOCK = 2;
  private static final int DECORATION_BUILTIN = 11;

  private static final int STORAGE_UNIFORM_CONSTANT = 0;
  private static final int STORAGE_INPUT = 1;
  private static final int STORAGE_UNIFORM = 2;
  private static final int STORAGE_OUTPUT = 3;

  record Resource(String name, int id, int typeId) {
  }

  final List<Resource> uniformBuffers = new ArrayList<>();
  final List<Resource> sampledImages = new ArrayList<>();
  final List<Resource> stageInputs = new ArrayList<>();
  final List<Resource> stageOutputs = new ArrayList<>();

  private final Map<Integer, String> names = new HashMap<>();
  private final Map<Integer, Map<Integer, Integer>> decorationOffsets = new HashMap<>();
  private final Set<Integer> builtinMemberStructs = new HashSet<>();
  private final Map<Integer, int[]> types = new HashMap<>();

  private SpirvReflection() {
  }

  static SpirvReflection parse(final IntBuffer spirv) throws ShaderCompileException {
    SpirvReflection reflection = new SpirvReflection();
    try {
      reflection.read(spirv);
    } catch (RuntimeException e) {
      throw new ShaderCompileException("Couldn't parse spirv (" + e + ")");
    }
    return reflection;
  }

  int decorationOffset(final Resource resource, final int decoration) throws ShaderCompileException {
    Integer offset = this.decorationOffsets.getOrDefault(resource.id(), Map.of()).get(decoration);
    if (offset == null) throw new ShaderCompileException("Couldn't find byte offset for location decoration of " + resource.name());
    return offset;
  }

  int imageDimension(final int typeId) {
    int[] type = this.types.get(this.stripArrays(this.pointee(typeId)));
    if (type != null && type[0] == OP_TYPE_SAMPLED_IMAGE) type = this.types.get(type[2]);
    return type != null && type[0] == OP_TYPE_IMAGE ? type[3] : 0;
  }

  int baseType(final int typeId) {
    int[] type = this.types.get(this.stripArrays(this.pointee(typeId)));
    while (type != null && (type[0] == OP_TYPE_VECTOR || type[0] == OP_TYPE_MATRIX)) type = this.types.get(type[2]);
    if (type == null) return BASETYPE_UNKNOWN;
    return switch (type[0]) {
      case OP_TYPE_BOOL -> BASETYPE_BOOLEAN;
      case OP_TYPE_STRUCT -> BASETYPE_STRUCT;
      case OP_TYPE_INT -> intBaseType(type[2], type[3] != 0);
      case OP_TYPE_FLOAT -> switch (type[2]) {
        case 16 -> 12;
        case 32 -> 13;
        case 64 -> 14;
        default -> BASETYPE_UNKNOWN;
      };
      default -> BASETYPE_UNKNOWN;
    };
  }

  private static int intBaseType(final int width, final boolean signed) {
    int signedType = switch (width) {
      case 8 -> 3;
      case 16 -> 5;
      case 32 -> 7;
      case 64 -> 9;
      default -> -1;
    };
    if (signedType < 0) return BASETYPE_UNKNOWN;
    return signed ? signedType : signedType + 1;
  }

  private void read(final IntBuffer spirv) throws ShaderCompileException {
    int length = spirv.remaining();
    if (length < HEADER_WORDS || spirv.get(0) != MAGIC) throw new ShaderCompileException("Couldn't parse spirv (bad header)");

    List<int[]> variables = new ArrayList<>();
    Set<Integer> interfaceIds = null;
    Set<Integer> builtinIds = new HashSet<>();
    Set<Integer> blockIds = new HashSet<>();

    int offset = HEADER_WORDS;
    while (offset < length) {
      int word = spirv.get(offset);
      int wordCount = word >>> 16;
      int opcode = word & 0xFFFF;
      if (wordCount == 0 || offset + wordCount > length) throw new ShaderCompileException("Couldn't parse spirv (truncated instruction)");

      switch (opcode) {
        case OP_NAME -> this.names.put(spirv.get(offset + 1), readString(spirv, offset + 2, offset + wordCount));
        case OP_ENTRY_POINT -> {
          if (interfaceIds == null) {
            interfaceIds = new HashSet<>();
            int ids = offset + 3 + stringWords(spirv, offset + 3, offset + wordCount);
            for (int i = ids; i < offset + wordCount; i++) interfaceIds.add(spirv.get(i));
          }
        }
        case OP_DECORATE -> {
          if (wordCount >= 3) {
            int target = spirv.get(offset + 1);
            int decoration = spirv.get(offset + 2);
            if (decoration == DECORATION_BUILTIN) builtinIds.add(target);
            if (decoration == DECORATION_BLOCK) blockIds.add(target);
            if (wordCount >= 4) this.decorationOffsets.computeIfAbsent(target, k -> new HashMap<>()).put(decoration, offset + 3);
          }
        }
        case OP_MEMBER_DECORATE -> {
          if (wordCount >= 4 && spirv.get(offset + 3) == DECORATION_BUILTIN) this.builtinMemberStructs.add(spirv.get(offset + 1));
        }
        case OP_TYPE_BOOL, OP_TYPE_INT, OP_TYPE_FLOAT, OP_TYPE_VECTOR, OP_TYPE_MATRIX, OP_TYPE_IMAGE, OP_TYPE_SAMPLED_IMAGE,
             OP_TYPE_ARRAY, OP_TYPE_RUNTIME_ARRAY, OP_TYPE_STRUCT -> this.types.put(spirv.get(offset + 1), typeInfo(spirv, opcode, offset, wordCount));
        case OP_TYPE_POINTER -> this.types.put(spirv.get(offset + 1), new int[]{opcode, spirv.get(offset + 2), spirv.get(offset + 3)});
        case OP_VARIABLE -> variables.add(new int[]{spirv.get(offset + 1), spirv.get(offset + 2), spirv.get(offset + 3)});
        default -> {
        }
      }
      offset += wordCount;
    }

    for (int[] variable : variables) {
      int typeId = variable[0];
      int id = variable[1];
      int storage = variable[2];
      int underlying = this.stripArrays(this.pointee(typeId));
      int[] type = this.types.get(underlying);
      if (type == null) continue;
      boolean builtin = builtinIds.contains(id) || this.builtinMemberStructs.contains(underlying);
      if (builtin) continue;

      switch (storage) {
        case STORAGE_INPUT, STORAGE_OUTPUT -> {
          if (interfaceIds != null && !interfaceIds.contains(id)) continue;
          String name = blockIds.contains(underlying) ? this.blockName(id, underlying) : this.name(id);
          (storage == STORAGE_INPUT ? this.stageInputs : this.stageOutputs).add(new Resource(name, id, typeId));
        }
        case STORAGE_UNIFORM -> {
          if (blockIds.contains(underlying)) this.uniformBuffers.add(new Resource(this.blockName(id, underlying), id, typeId));
        }
        case STORAGE_UNIFORM_CONSTANT -> {
          if (type[0] == OP_TYPE_SAMPLED_IMAGE) this.sampledImages.add(new Resource(this.name(id), id, typeId));
        }
        default -> {
        }
      }
    }
  }

  private String name(final int id) {
    return this.names.getOrDefault(id, "");
  }

  private String blockName(final int variableId, final int blockTypeId) {
    String blockName = this.name(blockTypeId);
    if (!blockName.isEmpty()) return blockName;
    String instanceName = this.name(variableId);
    return instanceName.isEmpty() ? "_" + blockTypeId + "_" + variableId : instanceName;
  }

  private int pointee(final int typeId) {
    int[] type = this.types.get(typeId);
    return type != null && type[0] == OP_TYPE_POINTER ? type[2] : typeId;
  }

  private int stripArrays(int typeId) {
    for (int[] type = this.types.get(typeId); type != null && (type[0] == OP_TYPE_ARRAY || type[0] == OP_TYPE_RUNTIME_ARRAY); type = this.types.get(typeId)) {
      typeId = type[2];
    }
    return typeId;
  }

  private static int[] typeInfo(final IntBuffer spirv, final int opcode, final int offset, final int wordCount) {
    int[] info = new int[Math.max(4, wordCount)];
    info[0] = opcode;
    for (int i = 1; i < wordCount; i++) info[i] = spirv.get(offset + i);
    return info;
  }

  private static int stringWords(final IntBuffer spirv, final int start, final int end) {
    for (int i = start; i < end; i++) {
      int word = spirv.get(i);
      if ((word & 0xFF) == 0 || (word & 0xFF00) == 0 || (word & 0xFF0000) == 0 || (word & 0xFF000000) == 0) return i - start + 1;
    }
    return end - start;
  }

  private static String readString(final IntBuffer spirv, final int start, final int end) {
    byte[] bytes = new byte[(end - start) * 4];
    int length = 0;
    outer:
    for (int i = start; i < end; i++) {
      int word = spirv.get(i);
      for (int shift = 0; shift < 32; shift += 8) {
        byte b = (byte) (word >>> shift);
        if (b == 0) break outer;
        bytes[length++] = b;
      }
    }
    return new String(bytes, 0, length, StandardCharsets.UTF_8);
  }
}
