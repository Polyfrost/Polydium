import net.fabricmc.loom.api.LoomGradleExtensionAPI

// Iris's Vulkan renderer on Polydium's own Vulkan backend for MC 26.1.2, relocated by ../iris-vulkan/sync.sh and nested into Polydium's 26.1 jar.
plugins {
    java
    id("dev.kikugie.loom-back-compat")
}

val minecraftVersion = "26.1.2"
val fabricApiVersion = "0.155.2+26.1.2"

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
        languageVersion = JavaLanguageVersion.of(25)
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
    implementation("net.fabricmc:fabric-loader:0.19.5")

    for (module in listOf(
        "fabric-api-base", "fabric-key-mapping-api-v1", "fabric-block-getter-api-v2", "fabric-renderer-api-v1",
        "fabric-rendering-fluids-v1", "fabric-resource-loader-v0", "fabric-resource-loader-v1", "fabric-lifecycle-events-v1",
    )) compileOnly(fabricApi.module(module, fabricApiVersion))

    compileOnly("maven.modrinth:sodium:mc26.1.2-0.9.2-fabric") { isTransitive = false }
    // Polydium's Vulkan backend (org.polyfrost.polydium.vulkan), which this renderer drives on 26.1
    compileOnly(files(rootDir.resolve("versions/26.1-fabric/build/classes/java/main")).builtBy(":26.1-fabric:compileJava"))
    // only for the forwarding mixins in src/forward
    compileOnly("maven.modrinth:iris:1.11.4+26.1-fabric") { isTransitive = false }
    // stock Iris nests these exact versions
    compileOnly("org.antlr:antlr4-runtime:4.13.1")
    compileOnly("io.github.douira:glsl-transformer:3.0.0-pre3")
    compileOnly("org.anarres:jcpp:1.4.14")
    compileOnly(files("libs/DHApi.jar"))
    // Polydium bundles these on 26.1
    compileOnly("org.lwjgl:lwjgl-vulkan:3.4.1")
    compileOnly("org.lwjgl:lwjgl-vma:3.4.1")
    compileOnly("org.lwjgl:lwjgl-shaderc:3.4.1")
    compileOnly("org.lwjgl:lwjgl-spvc:3.4.1")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
    options.compilerArgs.addAll(listOf("-Xmaxerrs", "5000"))
}

tasks.processResources {
    inputs.property("version", version)
    filesMatching("fabric.mod.json") { expand("version" to version) }
}
