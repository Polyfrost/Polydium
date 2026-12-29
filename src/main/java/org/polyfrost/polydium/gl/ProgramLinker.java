package org.polyfrost.polydium.gl;

import java.nio.ByteBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.opengl.GL32C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.KHRPushDescriptor;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkComputePipelineCreateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDescriptorUpdateTemplateCreateInfo;
import org.lwjgl.vulkan.VkDescriptorUpdateTemplateEntry;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkShaderModuleCreateInfo;
import org.polyfrost.polydium.gl.GlProgram.Resource;
import org.polyfrost.polydium.gl.GlProgram.Uniform;
import org.polyfrost.polydium.gl.Spirv.Variable;

/**
 * Links compiled stages the way OpenGL does, by name, and creates the Vulkan objects of the program.
 */
final class ProgramLinker {
    private final GlProgram program;
    private final Map<String, Integer> attributeBindings, outputBindings;
    private final Map<Glsl, int[]> code = new HashMap<>();
    private final Map<String, Resource> resources = new HashMap<>();
    /**
     * Uniforms by name, as every stage that uses one declares it.
     */
    private final Map<String, List<Integer>> offsets = new HashMap<>();
    private final Map<String, Spirv.Leaf> plain = new HashMap<>();
    private final List<Glsl> stages;

    private ProgramLinker(int name, List<Glsl> stages, Map<String, Integer> attributeBindings, Map<String, Integer> outputBindings) {
        this.program = new GlProgram(name);
        this.stages = stages;
        this.attributeBindings = attributeBindings;
        this.outputBindings = outputBindings;
    }

    static GlProgram link(int name, List<Glsl> stages, Map<String, Integer> attributeBindings, Map<String, Integer> outputBindings) throws GlslException {
        return new ProgramLinker(name, stages, attributeBindings, outputBindings).link();
    }

    private @Nullable Glsl stage(int type) throws GlslException {
        Glsl found = null;
        for (Glsl stage : stages) {
            if (stage.stage != type) continue;
            // shortcut: one shader object per stage, concatenate the sources when a mod splits a stage up
            if (found != null) throw new GlslException("ERROR: more than one shader for the same stage\n");
            found = stage;
        }
        return found;
    }

    private GlProgram link() throws GlslException {
        Glsl vertex = stage(GL20C.GL_VERTEX_SHADER), geometry = stage(GL32C.GL_GEOMETRY_SHADER), fragment = stage(GL20C.GL_FRAGMENT_SHADER), compute = stage(GL43C.GL_COMPUTE_SHADER);
        if (compute == null && vertex == null) throw new GlslException("ERROR: no vertex shader attached\n");
        Map<Glsl, Spirv> reflected = new HashMap<>();
        for (Glsl stage : stages) {
            Spirv spirv = stage == vertex && geometry != null ? stage.beforeGeometry() : stage.spirv;
            reflected.put(stage, spirv);
            code.put(stage, spirv.words.clone());
        }
        if (vertex != null) {
            attributes(vertex, reflected.get(vertex));
            Glsl producer = vertex;
            for (Glsl consumer : new Glsl[]{geometry, fragment}) {
                if (consumer == null) continue;
                varyings(producer, reflected.get(producer), consumer, reflected.get(consumer));
                producer = consumer;
            }
            if (fragment != null) outputs(fragment, reflected.get(fragment));
        }
        for (Glsl stage : stages) resources(stage, reflected.get(stage));
        uniforms();
        try {
            create(vertex, geometry, fragment, compute);
        } catch (GlslException e) {
            destroy(program);
            throw e;
        }
        return program;
    }

    /**
     * Applies glBindAttribLocation. Attributes without a location keep the one glslang chose where that is still free.
     */
    private void attributes(Glsl stage, Spirv spirv) throws GlslException {
        Map<Variable, Integer> chosen = place(stage, spirv, Spirv.INPUT, attributeBindings, GlVertexArray.ATTRIBUTES);
        for (Map.Entry<Variable, Integer> entry : chosen.entrySet()) {
            Variable variable = entry.getKey();
            int location = entry.getValue();
            for (int i = 0; i < spirv.locations(variable.type()); i++) {
                program.inputs |= 1 << (location + i);
                program.inputKinds[location + i] = spirv.kind(variable.type());
            }
            program.attributes.add(new GlProgram.Attribute(variable.name(), spirv.glType(spirv.elementType(variable.type())), spirv.elements(variable.type()), location));
        }
    }

    private void outputs(Glsl stage, Spirv spirv) throws GlslException {
        place(stage, spirv, Spirv.OUTPUT, outputBindings, GlFramebuffer.MAX_COLOR).forEach((variable, location) -> program.outputs.put(variable.name(), location));
    }

    private Map<Variable, Integer> place(Glsl stage, Spirv spirv, int storage, Map<String, Integer> bound, int limit) throws GlslException {
        int[] words = code.get(stage);
        Map<Variable, Integer> chosen = new LinkedHashMap<>();
        int used = 0;
        List<Variable> free = new ArrayList<>();
        for (Variable variable : spirv.variables) {
            if (variable.storage() != storage) continue;
            Integer location = bound.get(variable.name());
            if (location == null) {
                free.add(variable);
                continue;
            }
            chosen.put(variable, location);
            used |= mask(spirv, variable, location);
        }
        for (Variable variable : free) {
            int location = words[variable.decoration()];
            for (int next = 0; (used & mask(spirv, variable, location)) != 0; next++) location = next;
            chosen.put(variable, location);
            used |= mask(spirv, variable, location);
        }
        for (Map.Entry<Variable, Integer> entry : chosen.entrySet()) {
            if (entry.getValue() + spirv.locations(entry.getKey().type()) > limit) throw new GlslException("ERROR: too many locations used by " + entry.getKey().name() + "\n");
            words[entry.getKey().decoration()] = entry.getValue();
        }
        return chosen;
    }

    private static int mask(Spirv spirv, Variable variable, int location) {
        return ((1 << spirv.locations(variable.type())) - 1) << location;
    }

    private void varyings(Glsl producer, Spirv from, Glsl consumer, Spirv to) {
        int[] written = code.get(producer), read = code.get(consumer);
        Map<String, Integer> locations = new HashMap<>();
        int next = 0;
        for (Variable variable : from.variables) {
            if (variable.storage() != Spirv.OUTPUT) continue;
            int location = written[variable.decoration()];
            locations.put(variable.name(), location);
            next = Math.max(next, location + from.locations(variable.type()));
        }
        for (Variable variable : to.variables) {
            if (variable.storage() != Spirv.INPUT) continue;
            Integer location = locations.get(variable.name());
            // stages may also be matched by explicit locations under different names
            if (location == null && locations.containsValue(read[variable.decoration()]) && consumer.explicitVarying(variable.name())) continue;
            if (location == null) {
                location = next;
                next += to.locations(variable.type());
            }
            read[variable.decoration()] = location;
        }
    }

    private void resources(Glsl stage, Spirv spirv) throws GlslException {
        int[] words = code.get(stage);
        for (Variable variable : spirv.variables) {
            if (variable.storage() != Spirv.UNIFORM_CONSTANT && variable.storage() != Spirv.UNIFORM && variable.storage() != Spirv.STORAGE_BUFFER) continue;
            boolean defaults = variable.name().equals(Spirv.DEFAULT_BLOCK);
            String key = defaults ? variable.name() + stage.stage : variable.name();
            Resource resource = resources.get(key);
            if (resource == null) {
                resource = resource(stage, spirv, variable, defaults);
                resources.put(key, resource);
                program.resources.add(resource);
                program.slots += resource.points.length;
            }
            resource.stages |= vulkanStage(stage.stage);
            words[variable.decoration()] = resource.binding;
            if (!defaults) continue;
            int start = resource.uniforms;
            List<String> different = new ArrayList<>();
            spirv.leaves(variable, leaf -> {
                Spirv.Leaf known = plain.putIfAbsent(leaf.name(), leaf);
                if (known != null && (known.glType() != leaf.glType() || known.size() != leaf.size())) different.add(leaf.name());
                offsets.computeIfAbsent(leaf.name(), name -> new ArrayList<>()).add(start + leaf.offset());
            });
            if (!different.isEmpty()) throw new GlslException("ERROR: the stages declare these uniforms with different types: " + String.join(", ", different) + "\n");
        }
    }

    private Resource resource(Glsl stage, Spirv spirv, Variable variable, boolean defaults) {
        int binding = program.resources.size(), slot = program.slots, count = spirv.elements(variable.type());
        Resource resource;
        if (variable.storage() == Spirv.UNIFORM_CONSTANT) {
            int[] image = spirv.image(variable.type());
            boolean buffer = image[0] == Spirv.DIM_BUFFER, storage = image[3] == 2;
            int type = buffer ? storage ? VK12.VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER : VK12.VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER
                    : storage ? VK12.VK_DESCRIPTOR_TYPE_STORAGE_IMAGE : VK12.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER;
            int target = switch (image[0]) {
                case Spirv.DIM_1D -> GlState.T_1D;
                case Spirv.DIM_3D -> GlState.T_3D;
                case Spirv.DIM_CUBE -> GlState.T_CUBE;
                case Spirv.DIM_RECT -> GlState.T_RECT;
                case Spirv.DIM_BUFFER -> GlState.T_BUFFER;
                default -> image[1] != 0 ? GlState.T_2D_ARRAY : GlState.T_2D;
            };
            resource = new Resource(variable.name(), type, binding, slot, count, target, 0, -1);
        } else {
            int size = spirv.blockSize(variable), uniforms = -1;
            if (defaults) {
                uniforms = program.uniformSize + Vk.minUniformAlignment - 1 & -Vk.minUniformAlignment;
                program.uniformSize = uniforms + size;
            }
            boolean storage = variable.storage() == Spirv.STORAGE_BUFFER;
            resource = new Resource(variable.name(), storage ? VK12.VK_DESCRIPTOR_TYPE_STORAGE_BUFFER : VK12.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER, binding, slot, count, 0, size, uniforms);
            if (!defaults) {
                int index = program.uniformBlocks.size();
                (storage ? program.storageBlocks : program.uniformBlocks).add(resource);
                if (!storage) spirv.leaves(variable, leaf -> program.uniforms.add(new Uniform(leaf, index, -1, null)));
            }
        }
        if (stage.bound.contains(variable.name()))
            for (int i = 0; i < count; i++) resource.points[i] = spirv.words[variable.decoration()] + i;
        return resource;
    }

    /**
     * Gives every uniform outside blocks its location, and plain ones their initial value.
     */
    private void uniforms() {
        List<Uniform> located = new ArrayList<>();
        Map<Integer, Boolean> taken = new HashMap<>();
        List<Object> open = new ArrayList<>();
        for (Spirv.Leaf leaf : plain.values().stream().sorted(Comparator.comparingInt(Spirv.Leaf::offset)).toList()) open.add(leaf);
        for (Resource resource : program.resources) if (resource.size == 0) open.add(resource);
        Map<Object, Integer> chosen = new HashMap<>();
        for (Object uniform : open) {
            Integer location = explicit(base(uniform));
            if (location == null) continue;
            chosen.put(uniform, location);
            for (int i = 0; i < count(uniform); i++) taken.put(location + i, true);
        }
        int next = 0;
        for (Object uniform : open) {
            Integer location = chosen.get(uniform);
            if (location == null) {
                while (overlaps(taken, next, count(uniform))) next++;
                location = next;
                next += count(uniform);
            }
            if (uniform instanceof Spirv.Leaf leaf) {
                Uniform created = new Uniform(leaf, -1, location, null);
                created.offsets = offsets.get(leaf.name()).stream().mapToInt(Integer::intValue).toArray();
                located.add(created);
            } else if (uniform instanceof Resource resource) {
                int count = resource.points.length;
                String name = count > 1 ? resource.name + "[0]" : resource.name;
                located.add(new Uniform(new Spirv.Leaf(name, resourceType(resource), count, 0, count > 1 ? 4 : 0, 0), -1, location, resource));
            }
        }
        int size = 0;
        for (Uniform uniform : located) size = Math.max(size, uniform.location + uniform.leaf.size());
        program.byLocation = new Uniform[size];
        program.elements = new int[size];
        for (Uniform uniform : located) {
            String name = uniform.leaf.name();
            boolean array = name.endsWith("[0]");
            String base = array ? name.substring(0, name.length() - 3) : name;
            for (int i = 0; i < uniform.leaf.size(); i++) {
                program.byLocation[uniform.location + i] = uniform;
                program.elements[uniform.location + i] = i;
                if (array) program.locations.put(base + "[" + i + "]", uniform.location + i);
            }
            program.locations.put(base, uniform.location);
        }
        program.uniforms.addAll(0, located);
        if (program.uniformSize > 0) program.uniformData = MemoryUtil.nmemCallocChecked(1, program.uniformSize);
        for (Uniform uniform : located) {
            for (Glsl stage : stages) {
                double[] values = stage.initialValues.get(base(uniform.leaf));
                if (values != null && uniform.resource == null) initialize(uniform, values);
            }
        }
    }

    private int resourceType(Resource resource) {
        for (Glsl stage : stages) {
            for (Variable variable : stage.spirv.variables) {
                if (variable.storage() == Spirv.UNIFORM_CONSTANT && variable.name().equals(resource.name)) return stage.spirv.glType(stage.spirv.elementType(variable.type()));
            }
        }
        return 0x8B5E;
    }

    private @Nullable Integer explicit(String name) {
        for (Glsl stage : stages) if (stage.locations.containsKey(name)) return stage.locations.get(name);
        return null;
    }

    private static String base(Object uniform) {
        String name = uniform instanceof Spirv.Leaf leaf ? leaf.name() : ((Resource) uniform).name;
        return name.endsWith("[0]") ? name.substring(0, name.length() - 3) : name;
    }

    private static int count(Object uniform) {
        return uniform instanceof Spirv.Leaf leaf ? leaf.size() : ((Resource) uniform).points.length;
    }

    private static boolean overlaps(Map<Integer, Boolean> taken, int location, int count) {
        for (int i = 0; i < count; i++) if (taken.containsKey(location + i)) return true;
        return false;
    }

    private void initialize(Uniform uniform, double[] values) {
        int components = uniform.rows * uniform.columns;
        for (int element = 0; element < uniform.leaf.size(); element++) {
            for (int i = 0; i < components; i++) {
                double value;
                if (values.length == 1) value = uniform.columns == 1 || i % uniform.rows == i / uniform.rows ? values[0] : 0;
                else if (element * components + i < values.length) value = values[element * components + i];
                else return;
                int bits = uniform.kind == Spirv.FLOAT ? Float.floatToRawIntBits((float) value) : (int) (long) value;
                int at = element * uniform.leaf.arrayStride() + (uniform.columns > 1 ? i / uniform.rows * uniform.leaf.matrixStride() : 0) + i % uniform.rows * 4;
                for (int offset : uniform.offsets) MemoryUtil.memPutInt(program.uniformData + offset + at, bits);
            }
        }
    }

    private static int vulkanStage(int stage) {
        return switch (stage) {
            case GL20C.GL_VERTEX_SHADER -> VK12.VK_SHADER_STAGE_VERTEX_BIT;
            case GL32C.GL_GEOMETRY_SHADER -> VK12.VK_SHADER_STAGE_GEOMETRY_BIT;
            case GL43C.GL_COMPUTE_SHADER -> VK12.VK_SHADER_STAGE_COMPUTE_BIT;
            default -> VK12.VK_SHADER_STAGE_FRAGMENT_BIT;
        };
    }

    private void create(@Nullable Glsl vertex, @Nullable Glsl geometry, @Nullable Glsl fragment, @Nullable Glsl compute) throws GlslException {
        program.vertexModule = module(vertex);
        program.geometryModule = module(geometry);
        program.fragmentModule = module(fragment);
        program.computeModule = module(compute);
        if (compute != null) program.localSize = compute.spirv.localSize;
        int point = compute != null ? VK12.VK_PIPELINE_BIND_POINT_COMPUTE : VK12.VK_PIPELINE_BIND_POINT_GRAPHICS;
        int count = program.resources.size();
        // the many descriptors of a big program don't fit on the thread's stack
        try (MemoryStack stack = MemoryStack.create(65536 + count * 64).push()) {
            VkDescriptorSetLayoutBinding.Buffer bindings = VkDescriptorSetLayoutBinding.calloc(count, stack);
            VkDescriptorUpdateTemplateEntry.Buffer entries = VkDescriptorUpdateTemplateEntry.calloc(count, stack);
            for (int i = 0; i < count; i++) {
                Resource resource = program.resources.get(i);
                bindings.get(i).binding(resource.binding).descriptorType(resource.type).descriptorCount(resource.points.length).stageFlags(resource.stages);
                entries.get(i).dstBinding(resource.binding).descriptorCount(resource.points.length).descriptorType(resource.type)
                        .offset((long) resource.slot * GlProgram.DESCRIPTOR).stride(GlProgram.DESCRIPTOR);
            }
            LongBuffer out = stack.mallocLong(1);
            Vk.check(VK12.vkCreateDescriptorSetLayout(Vk.device, VkDescriptorSetLayoutCreateInfo.calloc(stack).sType$Default()
                    .flags(program.pushesDescriptors() ? KHRPushDescriptor.VK_DESCRIPTOR_SET_LAYOUT_CREATE_PUSH_DESCRIPTOR_BIT_KHR : 0).pBindings(bindings), null, out), "create a descriptor set layout");
            program.setLayout = out.get(0);
            Vk.check(VK12.vkCreatePipelineLayout(Vk.device, VkPipelineLayoutCreateInfo.calloc(stack).sType$Default()
                    .setLayoutCount(1).pSetLayouts(stack.longs(program.setLayout)), null, out), "create a pipeline layout");
            program.pipelineLayout = out.get(0);
            if (count > 0) {
                Vk.check(VK12.vkCreateDescriptorUpdateTemplate(Vk.device, VkDescriptorUpdateTemplateCreateInfo.calloc(stack).sType$Default()
                        .pDescriptorUpdateEntries(entries)
                        .templateType(program.pushesDescriptors() ? KHRPushDescriptor.VK_DESCRIPTOR_UPDATE_TEMPLATE_TYPE_PUSH_DESCRIPTORS_KHR : VK12.VK_DESCRIPTOR_UPDATE_TEMPLATE_TYPE_DESCRIPTOR_SET)
                        .descriptorSetLayout(program.setLayout).pipelineBindPoint(point).pipelineLayout(program.pipelineLayout), null, out), "create a descriptor update template");
                program.updateTemplate = out.get(0);
            }
            if (compute != null) {
                VkComputePipelineCreateInfo.Buffer info = VkComputePipelineCreateInfo.calloc(1, stack).sType$Default().pNext(Vk.robustness(stack)).layout(program.pipelineLayout);
                info.stage().sType$Default().stage(VK12.VK_SHADER_STAGE_COMPUTE_BIT).module(program.computeModule).pName(stack.UTF8("main"));
                Vk.check(VK12.vkCreateComputePipelines(Vk.device, 0, info, null, out), "create a compute pipeline");
                program.computePipeline = out.get(0);
            }
        }
    }

    private long module(@Nullable Glsl stage) throws GlslException {
        if (stage == null) return 0;
        int[] words = code.get(stage);
        ByteBuffer data = MemoryUtil.memAlloc(words.length * 4);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            data.asIntBuffer().put(words);
            LongBuffer out = stack.mallocLong(1);
            if (VK12.vkCreateShaderModule(Vk.device, VkShaderModuleCreateInfo.calloc(stack).sType$Default().pCode(data), null, out) != VK12.VK_SUCCESS)
                throw new GlslException("ERROR: the driver can't run this shader\n");
            return out.get(0);
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    /**
     * Frees everything once the submission being recorded has finished.
     */
    static void destroy(GlProgram program) {
        long[] pipelines = Pipelines.remove(program);
        MemoryUtil.nmemFree(program.uniformData);
        program.uniformData = 0;
        Frames.defer(() -> {
            for (long pipeline : pipelines) VK12.vkDestroyPipeline(Vk.device, pipeline, null);
            VK12.vkDestroyPipeline(Vk.device, program.computePipeline, null);
            for (long module : new long[]{program.vertexModule, program.geometryModule, program.fragmentModule, program.computeModule}) VK12.vkDestroyShaderModule(Vk.device, module, null);
            VK12.vkDestroyDescriptorUpdateTemplate(Vk.device, program.updateTemplate, null);
            VK12.vkDestroyPipelineLayout(Vk.device, program.pipelineLayout, null);
            VK12.vkDestroyDescriptorSetLayout(Vk.device, program.setLayout, null);
        });
    }
}
