package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.APIUtil;
//? if >= 26.1
import org.lwjgl.system.Callback;
import org.lwjgl.system.CallbackI;
import org.lwjgl.system.MemoryUtil;
//? if < 26.1
/*import org.lwjgl.system.libffi.FFICIF;*/
import org.lwjgl.system.libffi.LibFFI;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkCommandBuffer;

//? if >= 26.1
import java.lang.invoke.MethodHandles;

public final class VulkanBlendColor {
    public static final float[] COLOR = new float[4];
    private static @Nullable VkCommandBuffer reader;

    private VulkanBlendColor() {
    }

    public static void set(float red, float green, float blue, float alpha) {
        COLOR[0] = red;
        COLOR[1] = green;
        COLOR[2] = blue;
        COLOR[3] = alpha;
        if (reader != null)
            VK10.vkCmdSetBlendConstants(reader, COLOR);
    }

    public static void pipelineBound(VkCommandBuffer commandBuffer, boolean readsBlendConstants) {
        reader = readsBlendConstants ? commandBuffer : null;
        if (readsBlendConstants)
            VK10.vkCmdSetBlendConstants(commandBuffer, COLOR);
    }

    public static void passClosed() {
        reader = null;
    }

    //? if >= 26.2 {
    public interface Pipeline {
        boolean polydium$readsBlendConstants();

        void polydium$setReadsBlendConstants();
    }
    //?}

    @FunctionalInterface
    public interface Function extends CallbackI {
        //? if >= 26.3 {
        Callback.Descriptor DESCRIPTOR = new Callback.Descriptor(Function.class, MethodHandles.lookup(), APIUtil.apiCreateCIF(LibFFI.ffi_type_void,
            LibFFI.ffi_type_float, LibFFI.ffi_type_float, LibFFI.ffi_type_float, LibFFI.ffi_type_float));
        //?} else if >= 26.1 {
        /*Callback.Descriptor DESCRIPTOR = new Callback.Descriptor(MethodHandles.lookup(), APIUtil.apiCreateCIF(LibFFI.ffi_type_void,
            LibFFI.ffi_type_float, LibFFI.ffi_type_float, LibFFI.ffi_type_float, LibFFI.ffi_type_float));
        *///?} else {
        /*FFICIF CIF = APIUtil.apiCreateCIF(LibFFI.FFI_DEFAULT_ABI, LibFFI.ffi_type_void,
            LibFFI.ffi_type_float, LibFFI.ffi_type_float, LibFFI.ffi_type_float, LibFFI.ffi_type_float);
        *///?}

        //? if >= 26.1 {
        @Override
        default Callback.Descriptor getDescriptor() {
            return DESCRIPTOR;
        }
        //?} else {
        /*@Override
        default FFICIF getCallInterface() {
            return CIF;
        }
        *///?}

        @Override
        default void callback(long ret, long args) {
            this.invoke(
                MemoryUtil.memGetFloat(MemoryUtil.memGetAddress(args)),
                MemoryUtil.memGetFloat(MemoryUtil.memGetAddress(args + POINTER_SIZE)),
                MemoryUtil.memGetFloat(MemoryUtil.memGetAddress(args + 2L * POINTER_SIZE)),
                MemoryUtil.memGetFloat(MemoryUtil.memGetAddress(args + 3L * POINTER_SIZE))
            );
        }

        void invoke(float red, float green, float blue, float alpha);
    }
}
//?}
