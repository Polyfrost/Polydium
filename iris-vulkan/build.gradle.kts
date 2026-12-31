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

val minecraftVersion = "26.2"
val fabricApiVersion = "0.157.0+26.2"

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
        forRepository { maven("https://maven.caffeinemc.net/releases") }
        filter { includeGroupAndSubgroups("net.caffeinemc") }
    }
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

val headers = sourceSets.create("headers")
sourceSets.main {
    java.srcDir("src/forward/java")
    resources.srcDir("src/forward/resources")
}
headers.compileClasspath += sourceSets.main.get().compileClasspath
sourceSets.main { compileClasspath = headers.output + compileClasspath }

extensions.getByType<LoomGradleExtensionAPI>().accessWidenerPath = file("src/main/resources/polydium-iris.accesswidener")

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:0.19.5")

    for (module in listOf(
        "fabric-api-base", "fabric-key-mapping-api-v1", "fabric-block-getter-api-v2", "fabric-renderer-api-v1",
        "fabric-rendering-fluids-v1", "fabric-resource-loader-v0", "fabric-resource-loader-v1", "fabric-lifecycle-events-v1",
    )) compileOnly(fabricApi.module(module, fabricApiVersion))

    compileOnly("net.caffeinemc:sodium-fabric:0.9.4-beta.1+mc26.2") { isTransitive = false }
    val polydiumClasses = rootDir.resolve("versions/26.2-fabric/build/classes")
    compileOnly(files(polydiumClasses.resolve("java/main"), polydiumClasses.resolve("kotlin/main")).builtBy(":26.2-fabric:compileJava"))
    compileOnly("maven.modrinth:iris:1.11.4+26.2-fabric") { isTransitive = false }
    compileOnly("maven.modrinth:irisextra:CwHFvE2T") { isTransitive = false }
    compileOnly("org.antlr:antlr4-runtime:4.13.1")
    compileOnly("io.github.douira:glsl-transformer:3.0.0-pre3")
    compileOnly("org.anarres:jcpp:1.4.14")
    compileOnly(files("libs/DHApi.jar"))
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
}

tasks.processResources {
    val properties = mapOf("version" to project.version.toString())
    inputs.properties(properties)
    filesMatching("fabric.mod.json") { expand(properties) }
}
