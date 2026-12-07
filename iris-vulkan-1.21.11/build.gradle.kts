import dev.kikugie.loomx.LoomCompatDependencyExtension
import net.fabricmc.loom.api.LoomGradleExtensionAPI

// Iris's Vulkan renderer on Polydium's own Vulkan backend for MC 1.21.11, relocated by ../iris-vulkan/sync.sh and nested into Polydium's 1.21.11 jar.
// 1.21.11 is obfuscated: this compiles against Mojang names and remapJar writes the intermediary jar that gets nested.
plugins {
    java
    id("dev.kikugie.loom-back-compat")
}

val minecraftVersion = "1.21.11"
val fabricApiVersion = "0.141.6+1.21.11"

group = "org.polyfrost"
version = "1.12.3+mc$minecraftVersion"
base.archivesName = "polydium-iris-vulkan"

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    maven("https://maven.caffeinemc.net/releases")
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

// headers: compile-only stubs (Mod Menu) and the Iris API, which stock Iris provides at runtime
val headers = sourceSets.create("headers")
sourceSets.main {
    java.srcDir("src/forward/java")
    resources.srcDir("src/forward/resources")
}
headers.compileClasspath += sourceSets.main.get().compileClasspath
// before the stock Iris jar, whose older API lacks methods our implementation overrides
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
    // Polydium's Vulkan backend (org.polyfrost.polydium.vulkan), which this renderer drives on 1.21.11
    compileOnly(files(rootDir.resolve("versions/1.21.11-fabric/build/classes/java/main")).builtBy(":1.21.11-fabric:compileJava"))
    // only for the forwarding mixins in src/forward
    modCompileOnly("maven.modrinth:iris:1.10.8+1.21.11-fabric") { isTransitive = false }
    // stock Iris nests these exact versions
    compileOnly("org.antlr:antlr4-runtime:4.13.1")
    compileOnly("io.github.douira:glsl-transformer:3.0.0-pre3")
    compileOnly("org.anarres:jcpp:1.4.14")
    compileOnly(files("libs/DHApi.jar"))
    // Polydium bundles these on 1.21.11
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
    inputs.property("version", version)
    filesMatching("fabric.mod.json") { expand("version" to version) }
    // remapJar rewrites mixin targets to intermediary in place, so no refmap is built for the configs to point at
    filesMatching("polydium-iris*.json") { filter { line -> line.takeUnless { it.trimStart().startsWith("\"refmap\"") } } }
}
