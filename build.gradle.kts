import groovy.json.JsonOutput
import net.fabricmc.loom.task.prod.ClientProductionRunTask
import net.ltgt.gradle.errorprone.errorprone
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode

plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
    `maven-publish`
}

fun dep(name: String): String? = polyfrost.propOrNull("deps.$name")

val sodium = dep("sodium")
val iris = dep("iris")

sc.constants["sodium"] = sodium != null
sc.constants["iris"] = iris != null
sc.constants["skyboxify"] = dep("skyboxify") != null
sc.constants["languagereload"] = dep("languagereload") != null
sc.constants["xaerominimap"] = dep("xaerominimap") != null
sc.constants["xaeroworldmap"] = dep("xaeroworldmap") != null
sc.constants["modmenu"] = dep("modmenu") != null

group = polyfrost.prop("mod.group")

val sodiumMin = polyfrost.propOrNull("mod.sodium_min")
val irisMin = polyfrost.propOrNull("mod.iris_min")
val asyncParticlesBreaks = polyfrost.propOrNull("mod.asyncparticles_breaks")
val breaksJson: String = JsonOutput.toJson(
    buildMap<String, Any> {
        put("gpu_booster", "*")
        put("ichor", "*")
        put("lunarclient", "*")
        if (sodiumMin != null) put("sodium", "<$sodiumMin")
        if (irisMin != null) put("iris", "<$irisMin")
        if (asyncParticlesBreaks != null) put("asyncparticles", asyncParticlesBreaks.split(", "))
    },
)
val recommendsJson: String = JsonOutput.toJson(if (sodiumMin != null) mapOf("sodium" to ">=$sodiumMin") else emptyMap())

polyfrost {
    oneconfig()
    api()
    lint {
        // runs from the mixin config plugin before Mixin is set up, or transforms the classes Mixin applies to
        // the OpenGL translation layer is close to Polydium-Legacy's, which is Java as well, so that fixes apply to both
        javaPackages("org.polyfrost.polydium.early", "org.polyfrost.polydium.gl")
    }
    modJson {
        // patches Essential, so its mixins only apply when that is installed
        optionalMixins("mixins.polydium.late.json")
        property("breaks", breaksJson)
        property("recommends", recommendsJson)
    }
    publishing {
        // the Modrinth project also holds Polydium-Legacy's 1.8.9 uploads, which share this name
        displayName = "{version}"
    }
}

kotlin {
    compilerOptions {
        // no DefaultImpls classes, since nothing was compiled against older Kotlin versions of these interfaces
        jvmDefault = JvmDefaultMode.NO_COMPATIBILITY
        freeCompilerArgs.addAll(
            // evaluates assertions only with -ea, like Java
            "-Xassertions=jvm",
            // plain instanceof checks instead of an invokedynamic type switch, which costs more in per-frame code
            "-Xwhen-expressions=inline",
        )
    }
}

configurations.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "net.kyori" && requested.name == "adventure-platform-fabric" && requested.version == "7.0.0-SNAPSHOT") {
            useVersion("7.0.0")
        }
    }
}

if (sc.current.parsed < "26.3") {
    sourceSets.test { kotlin.exclude("**/TxTextFastPathTest.kt", "**/TransformWritesTest.kt") }
}

val vulkanBackport = sc.current.parsed >= "1.21.11" && sc.current.parsed < "26.2"
if (sc.current.parsed < "1.21.11") sourceSets.test { kotlin.exclude("**/RawGlTest.kt", "**/ReservedWordRetryTest.kt") }
if (!vulkanBackport) sourceSets.test { kotlin.exclude("**/GlslRelaxerTest.kt", "**/GlslTest.kt", "**/GlRedirectTest.kt", "**/IrisMixinTweaksTest.kt", "**/VulkanBlendOpTest.kt", "**/GlslDepthRemapTest.kt", "**/SpirvReflectionTest.kt") }
if (!vulkanBackport) {
    sourceSets.main {
        kotlin.exclude("org/polyfrost/polydium/vulkan/**/*.kt")
        // the 26.2 Iris port needs IrisVulkanGate, the only Java class left there
        if (sc.current.version != "26.2") java.exclude("org/polyfrost/polydium/vulkan/**")
        java.exclude(
            "org/polyfrost/polydium/gl/**",
            "org/polyfrost/polydium/mixin/client/perf/vulkan/backport/**",
            "org/polyfrost/polydium/mixin/client/perf/sodium/vulkan/**",
            "org/polyfrost/polydium/mixin/late/**",
        )
        resources.exclude(
            "assets/polydium/shaders/core/imgui.*",
            "assets/polydium/shaders/core/melinoe_*",
            "assets/polydium/shaders/include/melinoe_*",
            "assets/polydium/shaders/include/sodium/**",
            "assets/polydium/shaders/sodium/**",
        )
    }
}

if (sodium == null) {
    sourceSets.main { java.exclude("org/polyfrost/polydium/mixin/client/perf/sodium/**", "org/polyfrost/polydium/mixin/client/perf/sodiumextra/**") }
    sourceSets.test { kotlin.exclude("**/OcclusionCarveTest.kt", "**/OcclusionUnionTest.kt") }
}
if (iris == null) {
    sourceSets.main { java.exclude("org/polyfrost/polydium/mixin/client/perf/iris/**") }
}

if (sc.current.parsed < "1.21.8") sourceSets.main { resources.exclude("assets/polydium/shaders/core/gui_item_glint*") }
if (sc.current.parsed < "26.2") sourceSets.main { resources.exclude("assets/polydium/shaders/core/entity_instanced*") }

if (sc.current.parsed < "26.1") sourceSets.main { resources.exclude("assets/polydium/shaders/core/melinoe_*", "assets/polydium/shaders/include/melinoe_*") }

val lwjglPlatforms = listOf("windows", "windows-arm64", "linux", "macos", "macos-arm64")
if (vulkanBackport) {
    val lwjgl = polyfrost.prop("deps.lwjgl")
    // natives that are newer than the game's LWJGL, without the bindings and the core that a dependency would bring along
    val newerNatives = configurations.detachedConfiguration(
        *listOf("macos", "macos-arm64").map {
            dependencies.create("org.lwjgl:lwjgl-vulkan:${dep("moltenvk") ?: lwjgl}:natives-$it")
        }.toTypedArray(),
        // OpenGL shaders of mods need an option that the shaderc of LWJGL 3.3.3 doesn't have
        *dep("natives_shaderc")?.let { version ->
            lwjglPlatforms.map { dependencies.create("org.lwjgl:lwjgl-shaderc:$version:natives-$it") }.toTypedArray()
        }.orEmpty(),
    )
    newerNatives.isTransitive = false
    val newerNativesResources = tasks.register<Sync>("newerNativesResources") {
        from({ newerNatives.map { zipTree(it) } }) {
            for (os in listOf("linux", "macos", "windows")) include("$os/**", "META-INF/$os/**")
        }
        into(layout.buildDirectory.dir("generated/natives"))
    }
    sourceSets.main { resources.srcDir(newerNativesResources) }
}

dependencies {
    "com.github.bawnorton.mixinsquared:mixinsquared-fabric:${dep("mixin_squared")}".let {
        annotationProcessor(it)
        implementation(include(it)!!)
    }

    sodium?.let {
        modCompileOnly("maven.modrinth:sodium:$it") { isTransitive = false }
        // -Ppolydium.runtimeSodium runs dev/tests with Sodium; a value like mc26.3-0.9.4-fabric picks a release other than the compile one
        providers.gradleProperty("polydium.runtimeSodium").orNull?.let { runtime ->
            modLocalRuntime("maven.modrinth:sodium:${runtime.takeIf { "-" in it } ?: it}") { isTransitive = false }
            project.configurations.testRuntimeClasspath.configure { extendsFrom(project.configurations.localRuntime.get()) }
        }
    }
    iris?.let { modCompileOnly("maven.modrinth:iris:$it") { isTransitive = false } }
    dep("skyboxify")?.let { modCompileOnly("maven.modrinth:skyboxify:$it") { isTransitive = false } }
    dep("languagereload")?.let { modCompileOnly("maven.modrinth:language-reload:$it") { isTransitive = false } }
    dep("xaerominimap")?.let { modCompileOnly("maven.modrinth:xaeros-minimap:$it") { isTransitive = false } }
    dep("xaeroworldmap")?.let { modCompileOnly("maven.modrinth:xaeros-world-map:$it") { isTransitive = false } }
    dep("modmenu")?.let { modCompileOnly("com.terraformersmc:modmenu:$it") { isTransitive = false } }

    when (sc.current.version) {
        "1.21.11" -> include(project(":iris-vulkan-1.21.11"))
        "26.1" -> include(project(":iris-vulkan-26.1"))
        "26.2" -> include(project(":iris-vulkan"))
    }

    if (vulkanBackport) {
        val lwjgl = polyfrost.prop("deps.lwjgl")
        include(implementation("org.lwjgl:lwjgl-vulkan:$lwjgl")!!)
        for (module in listOf("vma", "shaderc", "spvc")) {
            include(implementation("org.lwjgl:lwjgl-$module:$lwjgl")!!)
            if (dep("natives_$module") == null) for (os in lwjglPlatforms) include(runtimeOnly("org.lwjgl:lwjgl-$module:$lwjgl:natives-$os")!!)
        }
    }
}

val modOutputGroup = listOf(sourceSets.main.get().output, sourceSets["api"].output)
    .flatMap { files(it.classesDirs, it.resourcesDir) }
    .joinToString(File.pathSeparator) { it.absolutePath }

loom.runConfigs.configureEach {
    jvmArguments.add("-Dfabric.classPathGroups=$modOutputGroup")
}

val sodiumTestClasses = tasks.register<Sync>("sodiumTestClasses") {
    val sodiumJars = sourceSets.main.get().compileClasspath.filter { it.name.startsWith("sodium-") }
    val patterns = listOf("net/caffeinemc/mods/sodium/**", "assets/sodium/shaders/**")

    // Gradle only tracks the jar behind a zipTree, not which of its files are included
    inputs.property("patterns", patterns)
    from({ sodiumJars.map { zipTree(it) } }) { include(patterns) }
    into(layout.buildDirectory.dir("sodium-test-classes"))
}

val bypassTest = sourceSets.create("bypassTest") {
    java.setSrcDirs(listOf(rootDir.resolve("src/bypassTest/java")))
    resources.setSrcDirs(listOf(rootDir.resolve("src/bypassTest/resources")))
    compileClasspath = sourceSets.test.get().compileClasspath
}

tasks.named<JavaCompile>(bypassTest.compileJavaTaskName) {
    options.compilerArgs.add("-proc:none")
    // the fixtures stand in for another mod's mixins, so Polydium's mixin rules don't apply to them
    options.errorprone.enabled = false
}

val bypassMods = listOf("CancelGuard", "CancelClient").map { mixin ->
    tasks.register<Jar>("bypassMod$mixin") {
        archiveFileName.set("$mixin.jar")
        destinationDirectory.set(layout.buildDirectory.dir("bypass-mod"))
        from(bypassTest.output)
        filesMatching("bypass-test.mixins.json") {
            expand("mixin" to mixin)
        }
    }
}

tasks.test {
    inputs.files(bypassMods)
    workingDir = layout.buildDirectory.dir("test-run").get().asFile
    systemProperty("polydium.bypassMods", layout.buildDirectory.dir("bypass-mod").get().asFile.absolutePath)
    doFirst {
        workingDir.mkdirs()
        val args = temporaryDir.resolve("classpath.args")
        val paths = classpath.filter { it.exists() }.asPath.replace('\\', '/')
        args.writeText("-cp \"$paths\"")
        systemProperty("polydium.testArgs", args.absolutePath)
    }
    classpath += files(sodiumTestClasses)
    systemProperty("fabric.classPathGroups", modOutputGroup)
    testLogging {
        exceptionFormat = TestExceptionFormat.FULL
    }
}

tasks.processResources {
    // the source quotes the `${breaks}` and `${recommends}` objects to stay valid JSON, since Loom parses it unexpanded
    val unquoted = listOf(breaksJson, recommendsJson)
    filesMatching("fabric.mod.json") {
        filter { line -> unquoted.fold(line) { acc, json -> acc.replace("\"$json\"", json) } }
    }
}

tasks.register<ClientProductionRunTask>("prodClient") {
    providers.gradleProperty("polydium.gameDir").orNull?.let { runDir.set(file(it)) }
}

tasks.matching { it.name == "createMinecraftArtifacts" }.configureEach {
    dependsOn("stonecutterGenerate")
}

// lets dependents such as PolyReflex test against unreleased builds via mavenLocal
publishing {
    publications.create<MavenPublication>("mod") {
        artifactId = polyfrost.prop("mod.id")
        artifact(loomx.modJar)
    }
}
