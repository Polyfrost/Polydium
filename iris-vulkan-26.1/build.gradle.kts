import net.fabricmc.loom.api.LoomGradleExtensionAPI

plugins {
    java
    id("dev.kikugie.loom-back-compat")
}

tasks.register<Exec>("rebuildIrisPatches") { commandLine("bash", rootDir.resolve("iris-vulkan/patches.sh").path, "rebuild", projectDir.path) }

val minecraftVersion = "26.1.2"
val fabricApiVersion = "0.155.2+26.1.2"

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
        languageVersion = JavaLanguageVersion.of(25)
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
    implementation("net.fabricmc:fabric-loader:0.19.5")

    for (module in listOf(
        "fabric-api-base", "fabric-key-mapping-api-v1", "fabric-block-getter-api-v2", "fabric-renderer-api-v1",
        "fabric-rendering-fluids-v1", "fabric-resource-loader-v0", "fabric-resource-loader-v1", "fabric-lifecycle-events-v1",
    )) compileOnly(fabricApi.module(module, fabricApiVersion))

    compileOnly("maven.modrinth:sodium:mc26.1.2-0.9.2-fabric") { isTransitive = false }
    val polydiumClasses = rootDir.resolve("versions/26.1-fabric/build/classes")
    compileOnly(files(polydiumClasses.resolve("java/main"), polydiumClasses.resolve("kotlin/main")).builtBy(":26.1-fabric:compileJava"))
    compileOnly("maven.modrinth:iris:1.11.4+26.1-fabric") { isTransitive = false }
    compileOnly("maven.modrinth:irisextra:CbejV57O") { isTransitive = false }
    compileOnly("org.antlr:antlr4-runtime:4.13.1")
    compileOnly("io.github.douira:glsl-transformer:3.0.0-pre3")
    compileOnly("org.anarres:jcpp:1.4.14")
    compileOnly(files("libs/DHApi.jar"))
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
    val properties = mapOf("version" to project.version.toString())
    inputs.properties(properties)
    filesMatching("fabric.mod.json") { expand(properties) }
}
