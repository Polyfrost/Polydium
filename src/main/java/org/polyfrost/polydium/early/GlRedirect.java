package org.polyfrost.polydium.early;

//? if >= 1.21.11 && < 26.2 {
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Gives LWJGL's native OpenGL methods Java bodies that call the translation layer, so mods reach it without being patched.
 */
public final class GlRedirect {
    private static final String GL_PACKAGE = "org/lwjgl/opengl/";
    private static final String OURS = "org/polyfrost/polydium/gl/";
    /**
     * Names of the classes in the gl package whose public methods implement OpenGL functions.
     */
    public static final List<String> IMPLEMENTATIONS = List.of(
            "GlArrays", "GlBuffers", "GlDraw", "GlFramebuffers", "GlGet", "GlPrograms", "GlQueries", "GlRaster", "GlSync", "GlTextures", "PixelTransfer"
    );
    private static final String[] SUFFIXES = {"ARB", "EXT", "KHR"};
    /**
     * Classes with the functions that core profile contexts, like Minecraft's, don't have.
     */
    private static final Pattern COMPATIBILITY = Pattern.compile("org/lwjgl/opengl/GL\\d\\d");

    /**
     * Whether the translation layer handles OpenGL calls. Classes loaded before this is set keep calling the driver's
     * functions, of which there are none.
     */
    public static volatile boolean active;

    /**
     * Name and descriptor to the class that implements it.
     */
    private static final Map<String, String> TARGETS = new HashMap<>();

    /**
     * Class names of the bindings that loaded too early.
     */
    public static final List<String> MISSED = new ArrayList<>();

    private GlRedirect() {
    }

    private static void readTargets() {
        ClassLoader loader = GlRedirect.class.getClassLoader();
        for (String name : IMPLEMENTATIONS) {
            String owner = OURS + name;
            try (InputStream in = loader.getResourceAsStream(owner + ".class")) {
                if (in == null) throw new IllegalStateException("Missing " + owner);
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public @Nullable MethodVisitor visitMethod(int access, String method, String desc, @Nullable String signature, String @Nullable [] exceptions) {
                        int wanted = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
                        if ((access & wanted) == wanted && (method.startsWith("gl") || method.startsWith("ngl"))) TARGETS.put(method + desc, owner);
                        return null;
                    }
                }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    /**
     * Implementation of a function as {name, owner}, or null.
     */
    private static String @Nullable [] find(String name, String desc) {
        String owner = TARGETS.get(name + desc);
        if (owner != null) return new String[]{name, owner};
        // LWJGL versions differ in which native methods have a checking method in front of them
        String unchecked = "n" + name;
        owner = TARGETS.get(unchecked + desc);
        if (owner != null) return new String[]{unchecked, owner};
        for (String suffix : SUFFIXES) {
            if (!name.endsWith(suffix)) continue;
            String core = name.substring(0, name.length() - suffix.length());
            owner = TARGETS.get(core + desc);
            if (owner != null) return new String[]{core, owner};
        }
        return null;
    }

    public static synchronized void transform(ClassNode target) {
        if (!active) {
            MISSED.add(target.name);
            return;
        }
        if (TARGETS.isEmpty()) readTargets();
        boolean silent = COMPATIBILITY.matcher(target.name).matches();
        Map<String, MethodNode> helpers = new HashMap<>();
        for (MethodNode method : target.methods) {
            if (target.name.equals(GL_PACKAGE + "GL")) {
                if (method.name.equals("createCapabilities")) replaceBody(method, new MethodInsnNode(Opcodes.INVOKESTATIC, target.name, "getCapabilities", "()L" + GL_PACKAGE + "GLCapabilities;", false));
                if (method.name.equals("getFunctionProvider")) replaceBody(method, new FieldInsnNode(Opcodes.GETSTATIC, OURS + "GlFunctions", "PROVIDER", "Lorg/lwjgl/system/FunctionProvider;"));
                continue;
            }
            if ((method.access & Opcodes.ACC_NATIVE) != 0) {
                method.access &= ~Opcodes.ACC_NATIVE;
                writeCall(method, silent);
                continue;
            }
            if (!method.name.startsWith("gl") && !method.name.startsWith("ngl")) continue;
            for (AbstractInsnNode insn : method.instructions) {
                if (!(insn instanceof MethodInsnNode call) || !call.owner.equals("org/lwjgl/system/JNI")) continue;
                String helper = "polydium$" + method.name;
                helpers.computeIfAbsent(helper + call.desc, key -> arrayCall(helper, method.name, call.desc, silent));
                call.owner = target.name;
                call.name = helper;
            }
        }
        target.methods.addAll(helpers.values());
    }

    /**
     * Makes the method return what a single instruction leaves on the stack.
     */
    private static void replaceBody(MethodNode method, AbstractInsnNode value) {
        method.instructions = new InsnList();
        method.tryCatchBlocks.clear();
        if (method.localVariables != null) method.localVariables.clear();
        method.instructions.add(value);
        method.instructions.add(new InsnNode(Opcodes.ARETURN));
        method.maxStack = 1;
    }

    private static void writeCall(MethodNode method, boolean silent) {
        String[] target = find(method.name, method.desc);
        int size = 0;
        if (target == null) {
            size = Type.getArgumentsAndReturnSizes(method.desc) >> 2;
            writeMissing(method, method.desc, silent);
        } else {
            for (Type type : Type.getArgumentTypes(method.desc)) {
                method.instructions.add(new VarInsnNode(type.getOpcode(Opcodes.ILOAD), size));
                size += type.getSize();
            }
            method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, target[1], target[0], method.desc, false));
        }
        method.instructions.add(new InsnNode(Type.getReturnType(method.desc).getOpcode(Opcodes.IRETURN)));
        method.maxStack = Math.max(size, 2);
        method.maxLocals = size;
    }

    /**
     * Without an implementation, functions of the compatibility profile fail as quietly as in a core profile context.
     */
    private static void writeMissing(MethodNode method, String desc, boolean silent) {
        if (!silent) method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "org/polyfrost/polydium/client/perf/RawGl", "missing", "()V", false));
        switch (Type.getReturnType(desc).getSort()) {
            case Type.VOID -> {
            }
            case Type.LONG -> method.instructions.add(new InsnNode(Opcodes.LCONST_0));
            case Type.FLOAT -> method.instructions.add(new InsnNode(Opcodes.FCONST_0));
            case Type.DOUBLE -> method.instructions.add(new InsnNode(Opcodes.DCONST_0));
            default -> method.instructions.add(new InsnNode(Opcodes.ICONST_0));
        }
    }

    /**
     * Array overloads call a function pointer with a pinned array as {@code JNI.callX(args..., address)}. The helper has the
     * same descriptor, copies arrays to native memory and calls the pointer version.
     */
    private static MethodNode arrayCall(String helper, String name, String callDesc, boolean silent) {
        MethodNode method = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, helper, callDesc, null, null);
        Type[] all = Type.getArgumentTypes(callDesc);
        Type result = Type.getReturnType(callDesc);
        int arguments = all.length - 1, locals = 0;
        for (Type type : all) locals += type.getSize();
        String plain = name.startsWith("n") ? name.substring(1) : name;
        String[] target = null;
        String targetDesc = null;
        // JNI signatures have no booleans, but the functions may
        for (String entry : TARGETS.keySet()) {
            int split = entry.indexOf('(');
            String candidate = entry.substring(0, split), desc = entry.substring(split);
            boolean suffixed = false;
            for (String suffix : SUFFIXES) suffixed |= plain.equals(candidate.substring(candidate.startsWith("n") ? 1 : 0) + suffix);
            if ((!suffixed && !candidate.equals(plain) && !candidate.equals("n" + plain)) || !matches(all, arguments, Type.getArgumentTypes(desc))) continue;
            target = new String[]{candidate, TARGETS.get(entry)};
            targetDesc = desc;
        }
        if (target == null || targetDesc == null) {
            writeMissing(method, callDesc, silent);
        } else {
            boolean writesBack = plain.startsWith("glGet") || plain.startsWith("glGen") || plain.startsWith("glCreate") || plain.startsWith("glRead");
            int copies = locals;
            for (int i = 0, slot = 0; i < arguments; slot += all[i++].getSize()) {
                if (all[i].getSort() != Type.ARRAY) continue;
                method.visitVarInsn(Opcodes.ALOAD, slot);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, OURS + "NativeArrays", "in", "(" + all[i].getDescriptor() + ")J", false);
                method.visitVarInsn(Opcodes.LSTORE, copies);
                copies += 2;
            }
            for (int i = 0, slot = 0, copy = locals; i < arguments; slot += all[i++].getSize()) {
                if (all[i].getSort() == Type.ARRAY) {
                    method.visitVarInsn(Opcodes.LLOAD, copy);
                    copy += 2;
                } else {
                    method.visitVarInsn(all[i].getOpcode(Opcodes.ILOAD), slot);
                }
            }
            method.visitMethodInsn(Opcodes.INVOKESTATIC, target[1], target[0], targetDesc, false);
            for (int i = 0, slot = 0, copy = locals; i < arguments; slot += all[i++].getSize()) {
                if (all[i].getSort() != Type.ARRAY) continue;
                method.visitVarInsn(Opcodes.LLOAD, copy);
                method.visitVarInsn(Opcodes.ALOAD, slot);
                method.visitMethodInsn(Opcodes.INVOKESTATIC, OURS + "NativeArrays", writesBack ? "out" : "free", "(J" + all[i].getDescriptor() + ")V", false);
                copy += 2;
            }
            locals = copies;
        }
        method.visitInsn(result.getOpcode(Opcodes.IRETURN));
        method.maxStack = locals + 8;
        method.maxLocals = locals;
        return method;
    }

    private static boolean matches(Type[] call, int arguments, Type[] target) {
        if (target.length != arguments) return false;
        for (int i = 0; i < arguments; i++) {
            Type wanted = call[i].getSort() == Type.ARRAY ? Type.LONG_TYPE : call[i];
            if (!wanted.equals(target[i]) && !(wanted.equals(Type.INT_TYPE) && target[i].equals(Type.BOOLEAN_TYPE))) return false;
        }
        return true;
    }
}
//?}
