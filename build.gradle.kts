@file:Suppress("UnstableApiUsage")

import dev.detekt.gradle.Detekt
import dev.kikugie.loomx.LoomCompatDependencyExtension
import dev.kikugie.loomx.LoomCompatProjectExtension
import dev.kikugie.stonecutter.build.StonecutterBuildExtension
import groovy.json.JsonOutput
import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.task.NestJarsAction
import net.fabricmc.loom.task.prod.ClientProductionRunTask
import net.ltgt.gradle.errorprone.errorprone
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    java
    `maven-publish`
    kotlin("jvm")
    id("dev.kikugie.loom-back-compat")
    id("me.modmuss50.mod-publish-plugin") version "2.2.0"
    id("dev.detekt") version "2.0.0-alpha.6"
    id("net.ltgt.errorprone") version "5.1.1"
    id("com.diffplug.spotless") version "8.11.0"
    checkstyle
}

val stonecutter = extensions.getByName("stonecutter") as StonecutterBuildExtension
val mcVersion = stonecutter.current.version

run {
    val (version, loader) = stonecutter.current.project.split("-", limit = 2)
    stonecutter.properties.tags(version, loader)
}

fun optionalProperty(name: String): String? = findProperty(name)?.toString()?.takeIf { it.isNotBlank() }

val sodium = optionalProperty("deps.sodium") != null
val iris = optionalProperty("deps.iris") != null

stonecutter constants {
    put("sodium", sodium)
    put("iris", iris)
    put("skyboxify", optionalProperty("deps.skyboxify") != null)
    put("languagereload", optionalProperty("deps.languagereload") != null)
    put("xaerominimap", optionalProperty("deps.xaerominimap") != null)
    put("xaeroworldmap", optionalProperty("deps.xaeroworldmap") != null)
    put("modmenu", optionalProperty("deps.modmenu") != null)
}

val minecraftPredicate = property("mod.mc_compat") as String
val modId = property("mod.id") as String
val modVersion = property("mod.version") as String
val fabricLoaderVersion = property("deps.fabric_loader") as String
val fabricLanguageKotlinVersion = property("deps.fabric_language_kotlin") as String
val compatibleVersions: List<String> = stonecutter.properties.rawOrNull("mod", "mc_releases")
    ?.asList().orEmpty().map { it.toString() }

group = property("mod.group") as String
version = "$modVersion+$mcVersion"
base.archivesName = modId

repositories {
    fun strictMaven(url: String, alias: String, vararg groups: String) = exclusiveContent {
        forRepository { maven(url) { name = alias } }
        filter { groups.forEach(::includeGroup) }
    }

    mavenCentral()
    google()
    maven("https://repo.polyfrost.org/releases")
    maven("https://repo.polyfrost.org/snapshots")
    maven("https://redirector.kotlinlang.org/maven/compose-dev")
    maven("https://jitpack.io") {
        content { includeGroupAndSubgroups("com.github") }
    }
    maven("https://maven.fabricmc.net/") {
        content { includeGroupAndSubgroups("net.fabricmc") }
    }
    maven("https://central.sonatype.com/repository/maven-snapshots") {
        content { includeGroup("net.kyori") }
    }
    strictMaven("https://maven.terraformersmc.com/releases/", "TerraformersMC", "com.terraformersmc")
    strictMaven("https://api.modrinth.com/maven", "Modrinth", "maven.modrinth")
    strictMaven("https://maven.bawnorton.com/releases", "Bawnorton", "com.github.bawnorton.mixinsquared")
    mavenLocal()
}

configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "net.kyori" && requested.name == "adventure-platform-fabric" && requested.version == "7.0.0-SNAPSHOT") {
            useVersion("7.0.0")
        }
    }
}

val javaVersion = if (stonecutter.current.parsed >= "26.1") 25 else 21

configure<KotlinJvmExtension> {
    jvmToolchain(javaVersion)
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)

    toolchain {
        vendor = JvmVendorSpec.ADOPTIUM
        languageVersion = JavaLanguageVersion.of(javaVersion)
    }
}

if (stonecutter.current.parsed < "26.3") {
    sourceSets.test { kotlin.exclude("**/TxTextFastPathTest.kt", "**/TransformWritesTest.kt") }
}

val vulkanBackport = stonecutter.current.parsed >= "1.21.11" && stonecutter.current.parsed < "26.2"
if (stonecutter.current.parsed < "1.21.11") sourceSets.test { kotlin.exclude("**/RawGlTest.kt", "**/ReservedWordRetryTest.kt") }
if (!vulkanBackport) sourceSets.test { kotlin.exclude("**/GlslRelaxerTest.kt", "**/IrisMixinTweaksTest.kt", "**/VulkanBlendOpTest.kt", "**/GlslDepthRemapTest.kt", "**/SpirvReflectionTest.kt") }
if (!vulkanBackport) sourceSets.main {
    java.exclude { it.path.startsWith("org/polyfrost/polydium/vulkan/") && !(mcVersion == "26.2" && it.name == "IrisVulkanGate.java") }
    java.exclude(
        "org/polyfrost/polydium/mixin/client/perf/vulkan/backport/**",
        "org/polyfrost/polydium/mixin/client/perf/sodium/vulkan/**",
        "org/polyfrost/polydium/mixin/late/**",
    )
    resources.exclude(
        "mixins.polydium.late.json",
        "assets/polydium/shaders/core/imgui.*",
        "assets/polydium/shaders/core/melinoe_*",
        "assets/polydium/shaders/include/melinoe_*",
        "assets/polydium/shaders/include/sodium/**",
        "assets/polydium/shaders/sodium/**",
    )
}

if (!sodium) {
    sourceSets.main { java.exclude("org/polyfrost/polydium/mixin/client/perf/sodium/**", "org/polyfrost/polydium/mixin/client/perf/sodiumextra/**") }
    sourceSets.test { kotlin.exclude("**/OcclusionCarveTest.kt", "**/OcclusionUnionTest.kt") }
}
if (!iris) {
    sourceSets.main { java.exclude("org/polyfrost/polydium/mixin/client/perf/iris/**") }
}

if (stonecutter.current.parsed < "1.21.8") sourceSets.main { resources.exclude("assets/polydium/shaders/core/gui_item_glint*") }
if (stonecutter.current.parsed < "26.2") sourceSets.main { resources.exclude("assets/polydium/shaders/core/entity_instanced*") }

if (vulkanBackport && stonecutter.current.parsed < "26.1") sourceSets.main {
    resources.exclude("assets/polydium/shaders/core/melinoe_*", "assets/polydium/shaders/include/melinoe_*")
}

val menuBlurFormat = if (stonecutter.current.parsed >= "1.21.11") "1.21.11" else "1.21.1"
sourceSets.main {
    resources.srcDir(rootProject.file("src/main/menu_blur/$menuBlurFormat"))
    if (menuBlurFormat == "1.21.11") resources.exclude("assets/polydium/shaders/post/menu_blur.vsh")
}

if (vulkanBackport) {
    val moltenVk = configurations.detachedConfiguration(*listOf("macos", "macos-arm64").map {
        dependencies.create("org.lwjgl:lwjgl-vulkan:${findProperty("deps.moltenvk") ?: property("deps.lwjgl")}:natives-$it")
    }.toTypedArray())
    val moltenVkResources = tasks.register<Sync>("moltenVkResources") {
        from({ moltenVk.map { zipTree(it) } }) { include("macos/**", "META-INF/macos/**") }
        into(layout.buildDirectory.dir("generated/moltenvk"))
    }
    sourceSets.main { resources.srcDir(moltenVkResources) }
}

val loomExt = extensions.getByName<LoomGradleExtensionAPI>("loom")

dependencies {
    // use the newest patch version so dependencies like Sodium work in dev runtime and mixin test
    minecraft("com.mojang:minecraft:${compatibleVersions.last()}")
    dependencies.extensions.getByType<LoomCompatDependencyExtension>().applyMojangMappings()

    implementation("org.jetbrains.kotlin:kotlin-stdlib:${property("deps.kotlin")}")
    annotationProcessor("io.github.llamalad7:mixinextras-common:${property("deps.mixin_extras")}")
    "com.github.bawnorton.mixinsquared:mixinsquared-fabric:${property("deps.mixin_squared")}".let {
        annotationProcessor(it)
        implementation(include(it)!!)
    }

    modLocalRuntime("me.djtheredstoner:DevAuth-fabric:${property("deps.devauth")}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("deps.fabric_api")}")
    modImplementation("net.fabricmc:fabric-loader:$fabricLoaderVersion")
    runtimeOnly("net.fabricmc:fabric-language-kotlin:$fabricLanguageKotlinVersion")

    val oneconfigVersion = property("deps.oneconfig") as String
    modImplementation("org.polyfrost.oneconfig:$mcVersion-fabric:$oneconfigVersion")

    optionalProperty("deps.sodium")?.let {
        modCompileOnly("maven.modrinth:sodium:$it") { isTransitive = false }
        // -Ppolydium.runtimeSodium runs dev/tests with Sodium; a value like mc26.3-0.9.4-fabric picks a release other than the compile one
        providers.gradleProperty("polydium.runtimeSodium").orNull?.let { runtime ->
            modLocalRuntime("maven.modrinth:sodium:${runtime.takeIf { "-" in it } ?: it}") { isTransitive = false }
            project.configurations.getByName("testRuntimeClasspath").extendsFrom(project.configurations.getByName("localRuntime"))
        }
    }
    optionalProperty("deps.iris")?.let {
        modCompileOnly("maven.modrinth:iris:$it") { isTransitive = false }
    }
    optionalProperty("deps.skyboxify")?.let {
        modCompileOnly("maven.modrinth:skyboxify:$it") { isTransitive = false }
    }
    optionalProperty("deps.languagereload")?.let {
        modCompileOnly("maven.modrinth:language-reload:$it") { isTransitive = false }
    }
    optionalProperty("deps.xaerominimap")?.let {
        modCompileOnly("maven.modrinth:xaeros-minimap:$it") { isTransitive = false }
    }
    optionalProperty("deps.xaeroworldmap")?.let {
        modCompileOnly("maven.modrinth:xaeros-world-map:$it") { isTransitive = false }
    }
    optionalProperty("deps.modmenu")?.let {
        modCompileOnly("com.terraformersmc:modmenu:$it") { isTransitive = false }
    }

    when (mcVersion) {
        "1.21.11" -> include(project(":iris-vulkan-1.21.11"))
        "26.1" -> include(project(":iris-vulkan-26.1"))
        "26.2" -> include(project(":iris-vulkan"))
    }

    if (vulkanBackport) {
        val lwjgl = property("deps.lwjgl") as String
        val platforms = listOf("windows", "windows-arm64", "linux", "macos", "macos-arm64")
        include(implementation("org.lwjgl:lwjgl-vulkan:$lwjgl")!!)
        for (module in listOf("vma", "shaderc", "spvc")) {
            include(implementation("org.lwjgl:lwjgl-$module:$lwjgl")!!)
            for (os in platforms) include(runtimeOnly("org.lwjgl:lwjgl-$module:$lwjgl:natives-$os")!!)
        }
    }

    testImplementation("org.junit.jupiter:junit-jupiter:${property("deps.junit")}")
    testImplementation("net.fabricmc:fabric-loader-junit:$fabricLoaderVersion")

    errorprone("com.google.errorprone:error_prone_core:${property("deps.errorprone")}")
}

spotless {
    kotlin {
        target("src/**/*.kt")
        ktlint()
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.errorprone {
        disableAllChecks = true
        error("UnnecessarilyFullyQualified")
    }

    val sourceSetName = sourceSets.find { it.compileJavaTaskName == name }!!.name
    finalizedBy("checkstyle${sourceSetName.capitalize()}")
}

tasks.withType<KotlinCompile>().configureEach {
    finalizedBy("spotlessKotlinCheck")
}

// the enabled Detekt rules need type resolution, which only the per-compilation tasks have
tasks.named<Detekt>("detekt") {
    enabled = false
    dependsOn(tasks.withType<Detekt>().matching { it.name != "detekt" && !it.name.endsWith("SourceSet") })
}

loomExt.mixin {
    defaultRefmapName.set("mixins.$modId.refmap.json")
}

loomExt.accessWidenerPath = stonecutter.process(
    rootProject.file("src/main/resources/$modId.accesswidener"),
    "build/processed.accesswidener",
)

val modOutputGroup = sourceSets.main.get().output
    .let { files(it.classesDirs, it.resourcesDir) }
    .joinToString(File.pathSeparator) { it.absolutePath }

loomExt.runs.configureEach {
    ideConfigGenerated(true)
    runDir("../../run")
    vmArg("-Dfabric.classPathGroups=$modOutputGroup")
    optionalProperty("polydium.quickPlay")?.let { programArgs("--quickPlaySingleplayer", it) }
}

val sodiumTestClasses = tasks.register<Sync>("sodiumTestClasses") {
    val sodium = sourceSets.main.get().compileClasspath.filter { it.name.startsWith("sodium-") }

    from({ sodium.map { zipTree(it) } }) {
        include("net/caffeinemc/mods/sodium/**", "assets/sodium/shaders/**")
    }
    into(layout.buildDirectory.dir("sodium-test-classes"))
}

val bypassTest = sourceSets.create("bypassTest") {
    java.setSrcDirs(listOf(rootProject.file("src/bypassTest/java")))
    resources.setSrcDirs(listOf(rootProject.file("src/bypassTest/resources")))
    compileClasspath = sourceSets.test.get().compileClasspath
}

tasks.named<JavaCompile>(bypassTest.compileJavaTaskName) {
    options.compilerArgs.add("-proc:none")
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
    useJUnitPlatform()
    systemProperty("fabric.classPathGroups", modOutputGroup)
    testLogging {
        showStackTraces = true
        exceptionFormat = TestExceptionFormat.FULL
    }
}

tasks.withType<ProcessResources>().configureEach {
    val modName = project.property("mod.name") as String
    val oneconfigVersion = project.property("deps.oneconfig") as String
    val sodiumMin = optionalProperty("mod.sodium_min")
    val asyncParticlesMin: String? = providers.gradleProperty("mod.asyncparticles_min").orNull
    val irisMin = optionalProperty("mod.iris_min")
    inputs.property("modId", modId)
    inputs.property("modName", modName)
    inputs.property("modVersion", modVersion)
    inputs.property("minorMcVersion", minecraftPredicate)
    inputs.property("oneconfigVersion", oneconfigVersion)
    inputs.property("sodiumMin", sodiumMin).optional(true)
    inputs.property("asyncParticlesMin", asyncParticlesMin).optional(true)
    inputs.property("irisMin", irisMin).optional(true)
    val breaks = buildMap {
        put("gpu_booster", "*")
        put("ichor", "*")
        put("lunarclient", "*")
        if (sodiumMin != null) put("sodium", "<$sodiumMin")
        if (irisMin != null) put("iris", "<$irisMin")
        if (asyncParticlesMin != null) {
            put("asyncparticles", "<${asyncParticlesMin}")
        }
    }
    inputs.property("breaks", breaks)
    val recommends = if (sodiumMin != null) mapOf("sodium" to ">=$sodiumMin") else emptyMap()
    filesMatching("fabric.mod.json") {
        // the source quotes `${deps}` to stay valid JSON, since Loom parses it unexpanded
        filter { line -> line.replace("\"\${breaks}\"", "\${breaks}").replace("\"\${recommends}\"", "\${recommends}") }
        expand(
            mapOf(
                "mod_id" to modId,
                "mod_name" to modName,
                "mod_version" to modVersion,
                "mod_description" to "Client performance optimizations for OneClient",
                "minor_mc_version" to minecraftPredicate,
                "oneconfig_version" to oneconfigVersion,
                "recommends" to JsonOutput.toJson(recommends),
                "breaks" to JsonOutput.toJson(breaks),
            ),
        )
    }
    filesMatching("mixins.*.json") {
        expand("id" to modId)
    }
    if (stonecutter.current.parsed < "1.21.11") {
        filesMatching("assets/polydium/shaders/post/menu_blur*.?sh") { path = "assets/minecraft/shaders/program/polydium_$name" }
    }
}

tasks.register<ClientProductionRunTask>("prodClient") {
    optionalProperty("polydium.gameDir")?.let { runDir.set(file(it)) }
}

tasks.matching { it.name == "createMinecraftArtifacts" }.configureEach {
    dependsOn("stonecutterGenerate")
}

val modrinthId = listOf("oneconfig.publish.modrinth", "publish.modrinth").firstNotNullOfOrNull(::optionalProperty)
val modrinthToken = listOf("oneconfig.publish.modrinth.token", "publish.modrinth.token", "modrinth.token")
    .firstNotNullOfOrNull(::optionalProperty)

val curseforgeId = listOf("oneconfig.publish.curseforge", "publish.curseforge").firstNotNullOfOrNull(::optionalProperty)
val curseforgeToken = listOf("oneconfig.publish.curseforge.token", "publish.curseforge.token", "curseforge.token")
    .firstNotNullOfOrNull(::optionalProperty)

val changelogFile = rootProject.file("CHANGELOG.md")

fun currentChangelogSection(): String? {
    if (!changelogFile.exists()) return null
    val headingPattern = Regex("^##\\s+\\[?v?" + Regex.escape(modVersion) + "]?(\\s.*)?$")
    val lines = changelogFile.readLines()
    val start = lines.indexOfFirst { headingPattern.matches(it.trimEnd()) }
    if (start < 0) return null
    val end = (start + 1 until lines.size).firstOrNull { lines[it].startsWith("## ") } ?: lines.size
    val section = lines.subList(start + 1, end)
    if (section.none { it.isNotBlank() && !it.trimStart().startsWith("#") }) return null
    return section.joinToString("\n").trim()
}

val validateChangelog = tasks.register("validateChangelog") {
    description = "Validates that the changelog is written for the current version."
    group = "publishing"
    doLast {
        if (currentChangelogSection() == null) {
            throw GradleException("Changelog for version $modVersion not found.")
        }
    }
}

tasks.publishMods.configure {
    dependsOn(validateChangelog)
}
tasks.matching { it.name == "publishModrinth" }.configureEach {
    dependsOn(validateChangelog)
}

val modJar = extensions.getByType<LoomCompatProjectExtension>().modJar

// lets dependents such as PolyReflex test against unreleased builds via mavenLocal
publishing {
    publications.create<MavenPublication>("mod") {
        artifactId = modId
        artifact(modJar)
    }
}

publishMods {
    file = modJar.flatMap { it.archiveFile }

    displayName = modVersion
    version = "v$modVersion"
    changelog = providers.provider { currentChangelogSection() ?: throw GradleException("Changelog for version $modVersion not found.") }
    type = STABLE

    modLoaders.add("fabric")

    dryRun = (modrinthId == null || modrinthToken == null) && (curseforgeId == null || curseforgeToken == null)

    if (modrinthId != null) {
        modrinth {
            projectId = modrinthId
            accessToken = modrinthToken.orEmpty()

            minecraftVersions.addAll(compatibleVersions.ifEmpty { listOf(mcVersion) })

            environment = CLIENT_ONLY

            requires("oneconfig")
            requires("fabric-api")
            requires("fabric-language-kotlin")
        }
    }

    if (curseforgeId != null) {
        curseforge {
            projectId = curseforgeId
            accessToken = curseforgeToken.orEmpty()

            minecraftVersions.addAll(compatibleVersions.ifEmpty { listOf(mcVersion) })

            client = true
            server = false

            requires("oneconfig")
            requires("fabric-api")
            requires("fabric-language-kotlin")
        }
    }
}
