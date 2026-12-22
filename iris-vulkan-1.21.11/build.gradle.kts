import dev.kikugie.loomx.LoomCompatDependencyExtension
import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    java
    id("dev.kikugie.loom-back-compat")
}

val irisPatches = rootDir.resolve("iris-vulkan/patches.sh").path
providers.exec {
    commandLine("bash", irisPatches, "apply", projectDir.path)
    isIgnoreExitValue = true
}.let { if (it.result.get().exitValue != 0) error(it.standardError.asText.get()) }
tasks.register<Exec>("rebuildIrisPatches") { commandLine("bash", irisPatches, "rebuild", projectDir.path) }

val minecraftVersion = "1.21.11"
val fabricApiVersion = "0.141.6+1.21.11"

group = "org.polyfrost"
version = "1.12.5+mc$minecraftVersion"
base.archivesName = "polydium-iris-vulkan"

repositories {
    mavenCentral()
    exclusiveContent {
        forRepository { maven("https://maven.fabricmc.net/") }
        filter { includeGroupAndSubgroups("net.fabricmc") }
    }
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
}

java {
    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(21)
    }
}

val headers = sourceSets.create("headers")
sourceSets.main {
    java.srcDir("../iris-vulkan/src/forward/java")
    resources.srcDir("../iris-vulkan/src/forward/resources")
}
headers.compileClasspath += sourceSets.main.get().compileClasspath
sourceSets.main { compileClasspath = headers.output + compileClasspath }

extensions.getByType<LoomGradleExtensionAPI>().accessWidenerPath = file("src/main/resources/polydium-iris.accesswidener")

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    dependencies.extensions.getByType<LoomCompatDependencyExtension>().applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:0.19.5")

    for (module in listOf(
        "fabric-api-base", "fabric-key-binding-api-v1", "fabric-block-view-api-v2", "fabric-renderer-api-v1",
        "fabric-rendering-fluids-v1", "fabric-resource-loader-v0", "fabric-resource-loader-v1", "fabric-lifecycle-events-v1",
    )) modCompileOnly(fabricApi.module(module, fabricApiVersion))

    modCompileOnly("maven.modrinth:sodium:mc1.21.11-0.8.15-beta.1-fabric") { isTransitive = false }
    val polydiumClasses = rootDir.resolve("versions/1.21.11-fabric/build/classes")
    compileOnly(files(polydiumClasses.resolve("java/main"), polydiumClasses.resolve("kotlin/main")).builtBy(":1.21.11-fabric:compileJava"))
    modCompileOnly("maven.modrinth:iris:1.10.8+1.21.11-fabric") { isTransitive = false }
    compileOnly("org.antlr:antlr4-runtime:4.13.1")
    compileOnly("io.github.douira:glsl-transformer:3.0.0-pre3")
    compileOnly("org.anarres:jcpp:1.4.14")
    compileOnly(files("libs/DHApi.jar"))
    compileOnly("org.lwjgl:lwjgl-vulkan:3.3.3")
    compileOnly("org.lwjgl:lwjgl-vma:3.3.3")
    compileOnly("org.lwjgl:lwjgl-shaderc:3.3.3")
    compileOnly("org.lwjgl:lwjgl-spvc:3.3.3")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 21
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000"))
}

tasks.processResources {
    val properties = mapOf("version" to project.version.toString())
    inputs.properties(properties)
    filesMatching("fabric.mod.json") { expand(properties) }
    filesMatching("polydium-iris*.json") { filter { line -> line.takeUnless { it.trimStart().startsWith("\"refmap\"") } } }
}
