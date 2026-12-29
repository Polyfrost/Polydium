package org.polyfrost.polydium.gl;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.lwjgl.system.FunctionProvider;
import org.lwjgl.system.MemoryUtil;
//? if >= 26.1 {
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.ValueLayout;
//?} else {
/*import org.lwjgl.system.APIUtil;
import org.lwjgl.system.CallbackI;
import org.lwjgl.system.Pointer;
import org.lwjgl.system.libffi.FFICIF;
import org.lwjgl.system.libffi.FFIType;
import org.lwjgl.system.libffi.LibFFI;
*///?}

/**
 * Native entry points of the translation layer, for libraries like NanoVG that call OpenGL from their own code.
 */
public final class GlFunctions {
    private static final List<Class<?>> IMPLEMENTATIONS = List.of(
            GlArrays.class, GlBuffers.class, GlDraw.class, GlFramebuffers.class, GlGet.class, GlPrograms.class, GlQueries.class, GlRaster.class, GlSync.class, GlTextures.class, PixelTransfer.class
    );
    private static final Map<String, Method> METHODS = new HashMap<>();
    /**
     * Never freed, the same as a driver's functions.
     */
    private static final Map<String, Long> ADDRESSES = new HashMap<>();
    //? if >= 26.1 {
    private static final MethodHandle FAILED;

    static {
        try {
            FAILED = MethodHandles.lookup().findStatic(GlFunctions.class, "failed", MethodType.methodType(void.class, String.class, Throwable.class));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
    //?}

    /**
     * What GL.getFunctionProvider returns while the translation layer is active.
     */
    public static final FunctionProvider PROVIDER = name -> address(MemoryUtil.memASCII(MemoryUtil.memAddress(name)));

    static {
        for (Class<?> implementation : IMPLEMENTATIONS) {
            for (Method method : implementation.getDeclaredMethods()) {
                String name = method.getName().startsWith("ngl") ? method.getName().substring(1) : method.getName();
                // the EXT variants with more parameters share the name of the core function
                if (name.startsWith("gl")) METHODS.merge(name, method, (a, b) -> a.getParameterCount() <= b.getParameterCount() ? a : b);
            }
        }
    }

    private GlFunctions() {
    }

    private static synchronized long address(String name) {
        return ADDRESSES.computeIfAbsent(name, key -> {
            Method method = METHODS.get(key);
            if (method == null) return 0L;
            try {
                return entry(key, MethodHandles.lookup().unreflect(method));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @SuppressWarnings("UnusedMethod") // called through a method handle on some versions
    private static void failed(String name, Throwable cause) {
        Vk.LOGGER.error("{} failed when called from native code", name, cause);
    }

    //? if >= 26.1 {
    // LWJGL needs native access as well
    @SuppressWarnings("restricted")
    private static long entry(String name, MethodHandle target) {
        MethodType type = target.type();
        MemoryLayout[] parameters = type.parameterList().stream().map(GlFunctions::layout).toArray(MemoryLayout[]::new);
        FunctionDescriptor descriptor = type.returnType() == void.class ? FunctionDescriptor.ofVoid(parameters) : FunctionDescriptor.of(layout(type.returnType()), parameters);
        // an exception that leaves the function would end the game
        MethodHandle logged = MethodHandles.filterReturnValue(FAILED.bindTo(name), MethodHandles.empty(MethodType.methodType(type.returnType())));
        MethodHandle safe = MethodHandles.catchException(target, Throwable.class, logged);
        return Linker.nativeLinker().upcallStub(safe, descriptor, Arena.global()).address();
    }

    private static MemoryLayout layout(Class<?> type) {
        if (type == int.class) return ValueLayout.JAVA_INT;
        if (type == float.class) return ValueLayout.JAVA_FLOAT;
        if (type == double.class) return ValueLayout.JAVA_DOUBLE;
        // pointers, sizes, and 64-bit integers are all longs
        return type == boolean.class ? ValueLayout.JAVA_BOOLEAN : ValueLayout.JAVA_LONG;
    }
    //?} else {
    /*private static long entry(String name, MethodHandle target) {
        return new Entry(name, target).address();
    }

    private static final class Entry implements CallbackI {
        private final String name;
        private final MethodHandle target;
        private final Class<?>[] parameters;
        private final FFICIF signature;

        Entry(String name, MethodHandle target) {
            this.name = name;
            parameters = target.type().parameterArray();
            this.target = target.asSpreader(Object[].class, parameters.length).asType(MethodType.methodType(Object.class, Object[].class));
            FFIType[] types = new FFIType[parameters.length];
            for (int i = 0; i < types.length; i++) types[i] = type(parameters[i]);
            signature = APIUtil.apiCreateCIF(LibFFI.FFI_DEFAULT_ABI, type(target.type().returnType()), types);
        }

        private static FFIType type(Class<?> type) {
            if (type == int.class) return LibFFI.ffi_type_sint32;
            if (type == float.class) return LibFFI.ffi_type_float;
            if (type == double.class) return LibFFI.ffi_type_double;
            if (type == boolean.class) return LibFFI.ffi_type_uint8;
            // pointers, sizes, and 64-bit integers are all longs
            return type == void.class ? LibFFI.ffi_type_void : LibFFI.ffi_type_pointer;
        }

        @Override
        public FFICIF getCallInterface() {
            return signature;
        }

        @Override
        public void callback(long result, long arguments) {
            Object[] values = new Object[parameters.length];
            for (int i = 0; i < values.length; i++) values[i] = value(parameters[i], MemoryUtil.memGetAddress(arguments + (long) i * Pointer.POINTER_SIZE));
            Object returned;
            try {
                returned = target.invokeExact(values);
            } catch (Throwable t) {
                // must not unwind into the native caller
                failed(name, t);
                return;
            }
            if (returned instanceof Integer number) APIUtil.apiClosureRet(result, number);
            else if (returned instanceof Boolean flag) APIUtil.apiClosureRet(result, flag);
            else if (returned instanceof Long pointer) APIUtil.apiClosureRetP(result, pointer);
        }

        private static Object value(Class<?> type, long at) {
            if (type == int.class) return MemoryUtil.memGetInt(at);
            if (type == float.class) return MemoryUtil.memGetFloat(at);
            if (type == double.class) return MemoryUtil.memGetDouble(at);
            if (type == boolean.class) return MemoryUtil.memGetByte(at) != 0;
            return MemoryUtil.memGetLong(at);
        }
    }
    *///?}
}
