package org.polyfrost.polydium.vulkan.glsl;

import org.polyfrost.polydium.vulkan.VulkanBindGroupLayout;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanUtils;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;

public record IntermediaryShaderModule(
  String name,
  @Nullable ByteBuffer spirv,
  List<SpvUniformBuffer> uniformBuffers,
  List<SpvSampler> samplers,
  List<SpvVariable> outputs,
  List<SpvVariable> inputs
) implements AutoCloseable {
  public static final IntermediaryShaderModule INVALID = new IntermediaryShaderModule(
    "invalid", null, new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>()
  );

  public static IntermediaryShaderModule createFromSpirv(final String filename, final ByteBuffer spirv, final boolean vertex) throws ShaderCompileException {
    List<SpvUniformBuffer> uniformBuffers = new ArrayList<>();
    List<SpvSampler> samplers = new ArrayList<>();
    List<SpvVariable> outputs = new ArrayList<>();
    List<SpvVariable> inputs = new ArrayList<>();
    SpirvReflection reflection = SpirvReflection.parse(spirv.asIntBuffer());

    for (SpirvReflection.Resource resource : reflection.uniformBuffers) {
      uniformBuffers.add(new SpvUniformBuffer(resource.name(), getDecorationOffset(reflection, resource, SpirvReflection.DECORATION_BINDING)));
    }

    for (SpirvReflection.Resource resource : reflection.sampledImages) {
      int bindingOffset = getDecorationOffset(reflection, resource, SpirvReflection.DECORATION_BINDING);
      samplers.add(new SpvSampler(resource.name(), bindingOffset, reflection.imageDimension(resource.typeId())));
    }

    for (SpirvReflection.Resource resource : reflection.stageOutputs) {
      outputs.add(new SpvVariable(resource.name(), getDecorationOffset(reflection, resource, SpirvReflection.DECORATION_LOCATION), 0));
    }

    for (SpirvReflection.Resource resource : reflection.stageInputs) {
      int locationOffset = getDecorationOffset(reflection, resource, SpirvReflection.DECORATION_LOCATION);
      inputs.add(new SpvVariable(resource.name(), locationOffset, reflection.baseType(resource.typeId())));
    }

    IntBuffer spvAsIntBuffer = spirv.asIntBuffer();

    if (vertex) {
      for (int i = 0; i < outputs.size(); i++) {
        spvAsIntBuffer.put(outputs.get(i).locationOffset(), i);
      }
    }

    return new IntermediaryShaderModule(filename, spirv, uniformBuffers, samplers, outputs, inputs);
  }

  @Override
  public void close() {
    MemoryUtil.memFree(this.spirv);
  }

  public void rebind(final List<String> inputVariables, final List<VulkanBindGroupLayout.Entry> entries, final boolean byIndex) throws ShaderCompileException {
    if (this.spirv == null) {
      throw new IllegalStateException("Attempt to use invalid shader");
    } else {
      IntBuffer spvAsIntBuffer = this.spirv.asIntBuffer();
      Set<String> remainingInputs = new HashSet<>();
      Set<String> remainingSamplers = new HashSet<>();
      Set<String> remainingUniformBuffers = new HashSet<>();

      for (SpvVariable input : this.inputs) {
        remainingInputs.add(input.name());
      }

      for (SpvUniformBuffer uniformBuffer : this.uniformBuffers) {
        remainingUniformBuffers.add(uniformBuffer.name());
      }

      for (SpvSampler sampler : this.samplers) {
        remainingSamplers.add(sampler.name());
      }

      String previousName = null;
      int attribLocation = 0;

      for (int i = 0; i < inputVariables.size(); i++) {
        String variableName = inputVariables.get(i);
        SpvVariable inputVariable = this.getInputVariable(variableName);
        if (inputVariable != null) {
          if (!variableName.equals(previousName)) {
            spvAsIntBuffer.put(inputVariable.locationOffset(), byIndex ? i : attribLocation);
            remainingInputs.remove(variableName);
          }

          attribLocation++;
          previousName = variableName;
        }
      }

      for (int ix = 0; ix < entries.size(); ix++) {
        VulkanBindGroupLayout.Entry entry = entries.get(ix);
        switch (entry.type()) {
          case UNIFORM_BUFFER:
            SpvUniformBuffer ubo = this.getUniformBuffer(entry.name());
            if (ubo != null) {
              spvAsIntBuffer.put(ubo.bindingOffset(), ix);
              remainingUniformBuffers.remove(entry.name());
            }
            break;
          case SAMPLED_IMAGE:
            SpvSampler samplerx = this.getSampler(entry.name());
            if (samplerx != null) {
              if (samplerx.dimensions() != 1 && samplerx.dimensions() != 3) {
                throw new ShaderCompileException(
                  "Unsupported texture dimensions '" + SpvcUtil.imageDimensionToString(samplerx.dimensions()) + "' for sampler " + entry.name()
                );
              }

              spvAsIntBuffer.put(samplerx.bindingOffset(), ix);
              remainingSamplers.remove(entry.name());
            }
            break;
          case TEXEL_BUFFER:
            SpvSampler sampler = this.getSampler(entry.name());
            if (sampler != null) {
              if (sampler.dimensions() != 5) {
                throw new ShaderCompileException(
                  "Unsupported texel buffer dimensions '" + SpvcUtil.imageDimensionToString(sampler.dimensions()) + "' for sampler " + entry.name()
                );
              }

              spvAsIntBuffer.put(sampler.bindingOffset(), ix);
              remainingSamplers.remove(entry.name());
            }
        }
      }

      if (byIndex) {
        attribLocation = inputVariables.size();
      }
      for (String name : remainingInputs) {
        spvAsIntBuffer.put(this.getInputVariable(name).locationOffset(), attribLocation++);
      }

      if (!remainingUniformBuffers.isEmpty()) {
        throw new ShaderCompileException("Shader expects uniform buffers which are not being provided: " + remainingUniformBuffers);
      } else if (!remainingSamplers.isEmpty()) {
        throw new ShaderCompileException("Shader expects samplers which are not being provided: " + remainingSamplers);
      }
    }
  }

  public long createVulkanShaderModule(final VulkanDevice device) {
    if (this.spirv == null) {
      throw new IllegalStateException("Attempt to use invalid shader");
    } else {
      MemoryStack stack = MemoryStack.stackPush();

      long var5;
      try {
        VkShaderModuleCreateInfo info = VkShaderModuleCreateInfo.calloc(stack).sType$Default().pCode(this.spirv);
        LongBuffer pointer = stack.callocLong(1);
        VulkanUtils.crashIfFailure(device, VK12.vkCreateShaderModule(device.vkDevice(), info, null, pointer), "Can't compile " + this.name);
        device.instance().debug().setObjectName(device.vkDevice(), 15, pointer.get(0), () -> this.name);
        var5 = pointer.get(0);
      } catch (Throwable var8) {
        if (stack != null) {
          try {
            stack.close();
          } catch (Throwable var7) {
            var8.addSuppressed(var7);
          }
        }

        throw var8;
      }

      if (stack != null) {
        stack.close();
      }

      return var5;
    }
  }

  private @Nullable SpvUniformBuffer getUniformBuffer(final String name) {
    for (SpvUniformBuffer ubo : this.uniformBuffers) {
      if (ubo.name().equals(name)) {
        return ubo;
      }
    }

    return null;
  }

  private @Nullable SpvSampler getSampler(final String name) {
    for (SpvSampler sampler : this.samplers) {
      if (sampler.name().equals(name)) {
        return sampler;
      }
    }

    return null;
  }

  private @Nullable SpvVariable getInputVariable(final String name) {
    for (SpvVariable variable : this.inputs) {
      if (variable.name().equals(name)) {
        return variable;
      }
    }

    return null;
  }

  private static int getDecorationOffset(final SpirvReflection reflection, final SpirvReflection.Resource resource, final int decoration) throws ShaderCompileException {
    int offset = reflection.decorationOffset(resource.id(), decoration);
    if (offset < 0) {
      throw new ShaderCompileException("Couldn't find byte offset for location decoration of " + resource.name());
    }
    return offset;
  }
}
