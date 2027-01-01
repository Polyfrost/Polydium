package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.logging.LogUtils
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.ShaderSource
//?} else
//import com.mojang.renderpearl.api.pipeline.ShaderSource
import com.mojang.renderpearl.api.pipeline.ShaderType
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.renderer.ShaderDefines
import net.minecraft.client.renderer.ShaderManager
import net.minecraft.resources.Identifier
import org.lwjgl.Version
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.shaderc.ShadercIncludeResult
//? if < 26.2 {
/*import org.polyfrost.polydium.vulkan.glsl.GlslCompiler
*///?}
import org.slf4j.Logger

import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.Arrays
import java.util.HexFormat
import java.util.TreeMap
import java.util.TreeSet
import java.util.zip.CRC32

object SpirvCache {
    private val LOGGER = LogUtils.getLogger()
    private const val FILE_MAGIC = 0x50505356
    private const val HEADER_SIZE = 8
    private const val SPIRV_MAGIC = 0x07230203
    private const val MIN_SPIRV_SIZE = 20
    private val MOVE_LOCK = Any()

    private var warnedWrite = false

    private object Game {
        @JvmField val DIRECTORY: Path = FabricLoader.getInstance().gameDir.resolve("polydium").resolve("spirv")

        @JvmField val VERSION: String = FabricLoader.getInstance().getModContainer("minecraft")
            .map { mod -> mod.metadata.version.friendlyString }.orElse("unknown")
    }

    //? if >= 26.3 {
    @JvmStatic fun file(zeroToOne: Boolean, drawParameters: Boolean, name: String, source: String, type: ShaderType, defines: ShaderDefines, configs: ShaderManager.Configs): Path? {
    //?} else {
    /*@JvmStatic fun file(name: String, source: String, type: ShaderType): Path? {
    *///?}
        try {
            val digest = sha256()
            update(digest, "polydium-spirv-1")
            update(digest, Game.VERSION)
            update(digest, Version.getVersion())
            //? if < 26.2 {
            /*update(digest, "backport")
            update(digest, GlslCompiler.OPTIONS)
            *///?}
            //? if >= 26.3 {
            update(digest, java.lang.Boolean.toString(zeroToOne))
            update(digest, java.lang.Boolean.toString(drawParameters))
            update(digest, java.lang.Boolean.toString(RenderSystem.getDevice().deviceInfo.hintsAndWorkarounds().isExplicitDepthRequired))
            //?}
            update(digest, name)
            update(digest, type.name)
            update(digest, source)
            //? if >= 26.3 {
            for (macro in TreeMap(defines.values()).entries) {
                update(digest, macro.key)
                update(digest, macro.value)
            }
            update(digest, "flags")
            for (flag in TreeSet(defines.flags())) {
                update(digest, flag)
            }
            digest.update(includesDigest(configs))
            //?}
            return Game.DIRECTORY.resolve("${HexFormat.of().formatHex(digest.digest(), 0, 20)}.spv")
        } catch (ignored: RuntimeException) {
            return null
        }
    }

    @JvmStatic fun read(file: Path): ByteBuffer? {
        val bytes: ByteArray
        try {
            bytes = Files.readAllBytes(file)
        } catch (ignored: IOException) {
            return null
        } catch (ignored: RuntimeException) {
            return null
        }
        val size = bytes.size - HEADER_SIZE
        if (size < MIN_SPIRV_SIZE || size % 4 != 0) {
            return null
        }
        val header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val crc = CRC32()
        crc.update(bytes, HEADER_SIZE, size)
        if (header.getInt(0) != FILE_MAGIC || header.getInt(4) != crc.value.toInt() || header.getInt(HEADER_SIZE) != SPIRV_MAGIC) {
            return null
        }
        val spirv = MemoryUtil.memAlloc(size)
        spirv.put(0, bytes, HEADER_SIZE, size)
        return spirv
    }

    @JvmStatic fun write(file: Path, spirv: ByteBuffer) {
        try {
            val bytes = ByteArray(HEADER_SIZE + spirv.remaining())
            spirv.get(spirv.position(), bytes, HEADER_SIZE, spirv.remaining())
            val crc = CRC32()
            crc.update(bytes, HEADER_SIZE, bytes.size - HEADER_SIZE)
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(0, FILE_MAGIC).putInt(4, crc.value.toInt())
            val directory = file.toAbsolutePath().parent
            Files.createDirectories(directory)
            val temporary = Files.createTempFile(directory, "spv", ".tmp")
            try {
                Files.write(temporary, bytes)
                synchronized(MOVE_LOCK) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING)
                }
            } finally {
                Files.deleteIfExists(temporary)
            }
        } catch (e: IOException) {
            if (!warnedWrite) {
                warnedWrite = true
                LOGGER.warn("Could not write shader cache file {}", file, e)
            }
        } catch (e: RuntimeException) {
            if (!warnedWrite) {
                warnedWrite = true
                LOGGER.warn("Could not write shader cache file {}", file, e)
            }
        }
    }

    //? if >= 26.3 {
    @JvmStatic private fun includesDigest(configs: ShaderManager.Configs): ByteArray {
        val holder = configs as ShaderIncludesDigest
        val cached = holder.`polydium$includesDigest`()
        if (cached != null) {
            return cached
        }
        val ids = ArrayList<Identifier>(configs.includeSources().keys)
        ids.sort()
        val digest = sha256()
        for (id in ids) {
            update(digest, id.toString())
            val include = configs.getInclude(id)
            // Minecraft doesn't null-terminate include contents, so content() would read past the allocation
            val contents = MemoryUtil.memByteBufferSafe(
                MemoryUtil.memGetAddress(include.includeResultPtr() + ShadercIncludeResult.CONTENT),
                ShadercIncludeResult.ncontent_length(include.includeResultPtr()).toInt())
            digest.update(longBytes((if (contents == null) -1 else contents.remaining()).toLong()))
            if (contents != null) {
                digest.update(contents)
            }
        }
        val result = digest.digest()
        holder.`polydium$setIncludesDigest`(result)
        return result
    }
    //?}

    @JvmStatic private fun update(digest: MessageDigest, value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        digest.update(longBytes(bytes.size.toLong()))
        digest.update(bytes)
    }

    @JvmStatic private fun longBytes(value: Long): ByteArray = ByteBuffer.allocate(java.lang.Long.BYTES).putLong(value).array()

    @JvmStatic private fun sha256(): MessageDigest {
        try {
            return MessageDigest.getInstance("SHA-256")
        } catch (e: NoSuchAlgorithmException) {
            throw IllegalStateException(e)
        }
    }

    @JvmStatic fun main(args: Array<String>) {
        val file = Files.createTempFile("polydium-spirv", ".spv")
        val spirv = MemoryUtil.memAlloc(24).order(ByteOrder.nativeOrder())
        spirv.putInt(0, SPIRV_MAGIC).putInt(20, 42)
        write(file, spirv)
        val back = read(file)
        check(back != null && back.remaining() == 24 && back.order(ByteOrder.nativeOrder()).getInt(20) == 42, "round trip")
        val bytes = Files.readAllBytes(file)
        bytes[bytes.size - 1] = (bytes[bytes.size - 1].toInt() xor 1).toByte()
        Files.write(file, bytes)
        check(read(file) == null, "corrupt payload")
        Files.write(file, Arrays.copyOf(bytes, 12))
        check(read(file) == null, "truncated")
        Files.delete(file)
        check(read(file) == null, "missing")
        System.out.println("SpirvCache ok")
    }

    @JvmStatic private fun check(ok: Boolean, what: String) {
        if (!ok) {
            throw AssertionError(what)
        }
    }
}
//?}
