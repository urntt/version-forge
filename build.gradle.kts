import java.net.URI
import java.security.MessageDigest
import net.fabricmc.loom.task.RemapJarTask
import net.fabricmc.loom.task.RunGameTask
import org.apache.commons.lang3.SystemUtils

plugins {
    idea
    java
    id("gg.essential.loom")
    id("dev.architectury.architectury-pack200")
    id("com.gradleup.shadow")
}

apply(from = "gradle/newer-assets.gradle.kts")

val mod_version: String by project
val minecraft_version: String by project
val forge_version: String by project
val mcp_mappings: String by project
val java_version: String by project
val mixin_version: String by project
val mixin_processor_version: String by project
val viaforge_version: String by project
val oneconfig_version: String by project
val oneconfig_wrapper_version: String by project
val junit_version: String by project

// Runs the client game tests with ViaForge, through which they join a newer server.
val viaForgeRuntime = providers.gradleProperty("viaForgeRuntime").orNull.toBoolean()

// Runs the development client and the client game tests with OneConfig.
val oneConfigRuntime = providers.gradleProperty("oneConfigRuntime").orNull.toBoolean()
val oneConfigTweaker = "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker"

val mixinTweaker = "org.spongepowered.asm.launch.MixinTweaker"

val modId = rootProject.name
val mixinConfig = "mixins.$modId.json"
val corePlugin = "com.urntt.version.core.CorePlugin"
val gameTestMixinConfig = "mixins.$modId-gametest.json"
val gameTestRunDir = "build/run/clientGameTest"

version = "$mod_version+$minecraft_version"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(java_version))
}

// Forge discovers a development mod's assets next to its classes.
sourceSets.main {
    output.setResourcesDir(sourceSets.main.flatMap { it.java.classesDirectory })
}

// A development-only mod that runs the client game tests; only the runClientGameTest task loads it.
val gametest: SourceSet by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().output + sourceSets.main.get().runtimeClasspath
    output.setResourcesDir(java.classesDirectory)
}

// Libraries bundled into the mod's jar: only Mixin, which Forge 1.8.9 does not ship.
val bundled: Configuration by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}

loom {
    runConfigs {
        "client" {
            if (SystemUtils.IS_OS_MAC_OSX) {
                // This argument causes a crash on macOS.
                vmArgs.remove("-XstartOnFirstThread")
            }
            programArgs("--tweakClass", mixinTweaker)
            vmArg("-Dfml.coreMods.load=$corePlugin")
            if (oneConfigRuntime) {
                programArgs("--tweakClass", oneConfigTweaker)
            }
        }
        remove(getByName("server"))
        create("clientGameTest") {
            client()
            name("Client Game Test")
            source(gametest)
            runDir(gameTestRunDir)
            programArgs("--tweakClass", mixinTweaker)
            vmArg("-Dfml.coreMods.load=$corePlugin")
            // The game test's own mixins, for what tests cannot reach otherwise.
            programArgs("--mixin", gameTestMixinConfig)
            if (oneConfigRuntime) {
                programArgs("--tweakClass", oneConfigTweaker)
            }
            isIdeConfigGenerated = false
        }
    }
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
        mixinConfig(mixinConfig)
    }
    // Mixin's annotation processor writes a refmap for each source set with mixins: the game test has its own.
    mixin {
        useLegacyMixinAp.set(true)
        add(sourceSets.main.get(), "mixins.$modId.refmap.json")
        add(gametest, "mixins.$modId-gametest.refmap.json")
    }
}

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/maven/") {
        content {
            includeGroup("org.spongepowered")
        }
    }
    maven("https://repo.polyfrost.org/releases") {
        content {
            includeGroup("cc.polyfrost")
        }
    }
    // ViaForge is only on GitHub.
    ivy("https://github.com/urntt/ViaForge/releases/download") {
        patternLayout {
            artifact("v[revision]/[module]-[revision].[ext]")
        }
        metadataSources {
            artifact()
        }
        content {
            includeModule("com.viaversion", "viaforge-mc189")
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraft_version")
    mappings("de.oceanlabs.mcp:mcp_stable:$mcp_mappings")
    forge("net.minecraftforge:forge:$forge_version")

    bundled("org.spongepowered:mixin:$mixin_version") {
        isTransitive = false
    }
    annotationProcessor("org.spongepowered:mixin:$mixin_processor_version:processor")
    "gametestAnnotationProcessor"("org.spongepowered:mixin:$mixin_processor_version:processor")

    // Optional: the mod loads without them.
    modCompileOnly("com.viaversion:viaforge-mc189:$viaforge_version")
    modCompileOnly("cc.polyfrost:oneconfig-1.8.9-forge:$oneconfig_version") {
        isTransitive = false
    }
    if (oneConfigRuntime) {
        // Polyfrost's launch wrapper downloads and loads OneConfig when the game starts.
        runtimeOnly("cc.polyfrost:oneconfig-wrapper-launchwrapper:$oneconfig_wrapper_version")
    }

    testImplementation(platform("org.junit:junit-bom:$junit_version"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
}

tasks.withType<RunGameTask>().configureEach {
    // On CI, Loom would wrap the game in its own xvfb-run call, which fails to launch Forge 1.8.9. Headless runs
    // use an outer xvfb-run instead, as the README and the build workflow do.
    useXvfb.set(false)
}

// Start every game test run from a fresh installation, so the tests see the real defaults.
val cleanClientGameTestRun by tasks.registering(Delete::class) {
    delete(gameTestRunDir)
}
tasks.withType<RunGameTask>().matching { it.name == "runClientGameTest" }.configureEach {
    dependsOn(cleanClientGameTestRun)
    // Without a sound device, the game's sound engine would not start. This lets it play into nothing, with a device too.
    environment("ALSOFT_DRIVERS", "null")
    // -PgameTests=<class>,<class> runs only those tests, and -PgameTests=1/3 the first of three parts.
    providers.gradleProperty("gameTests").orNull?.let { systemProperty("version.gametests", it) }
}

// The newer server for the ViaForge game test, downloaded from Mojang and checked against its SHA-1.
val downloadNewerServer by tasks.registering {
    val url = providers.gradleProperty("newer_server_url").get()
    val sha1 = providers.gradleProperty("newer_server_sha1").get()
    val jar = layout.buildDirectory.file("newer-server/server.jar")
    inputs.property("sha1", sha1)
    outputs.file(jar)
    doLast {
        val bytes = URI.create(url).toURL().readBytes()
        val found = MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }
        if (found != sha1) {
            throw GradleException("The server from $url has the SHA-1 $found, expected $sha1")
        }
        jar.get().asFile.writeBytes(bytes)
    }
}
// ViaForge hooks into Forge's own start, which only works from the folder where players put it, not from the class path.
val installViaForge by tasks.registering(Copy::class) {
    mustRunAfter(cleanClientGameTestRun)
    from(configurations.compileClasspath.map { files -> files.filter { it.name.startsWith("viaforge") } })
    into("$gameTestRunDir/mods")
}
if (viaForgeRuntime) {
    tasks.withType<RunGameTask>().matching { it.name == "runClientGameTest" }.configureEach {
        dependsOn(downloadNewerServer, installViaForge)
        systemProperty("version.gametest.newerServer", downloadNewerServer.get().outputs.files.singleFile.absolutePath)
    }
}

tasks.processResources {
    val properties = mapOf(
        "version" to project.version,
        "minecraft_version" to minecraft_version,
        "java_version" to java_version,
    )
    inputs.properties(properties)
    filesMatching(listOf("mcmod.info", "version.properties", mixinConfig)) {
        expand(properties)
    }
}

tasks.named<ProcessResources>("processGametestResources") {
    val properties = mapOf("java_version" to java_version)
    inputs.properties(properties)
    filesMatching(gameTestMixinConfig) {
        expand(properties)
    }
}

tasks.withType<Jar>().configureEach {
    manifest.attributes(
        // Mixin's tweaker loads the mod's mixins and its core plugin; the mod still loads as a normal Forge mod.
        "TweakClass" to mixinTweaker,
        "MixinConfigs" to mixinConfig,
        "FMLCorePlugin" to corePlugin,
        "FMLCorePluginContainsFMLMod" to "true",
        "ForceLoadAsMod" to "true",
    )
}

// Only the remapped jar belongs in build/libs: the mod's classes plus Mixin, remapped to the game's runtime names.
tasks.jar {
    archiveClassifier.set("dev")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
}

tasks.shadowJar {
    archiveClassifier.set("dev-bundled")
    destinationDirectory.set(layout.buildDirectory.dir("intermediates"))
    configurations = listOf(bundled)
    // Mixin's jar also holds its annotation processor, which only the build uses.
    exclude("org/spongepowered/tools/obfuscation/**")
    exclude("META-INF/services/javax.annotation.processing.Processor")
    exclude("META-INF/services/org.spongepowered.tools.obfuscation.service.IObfuscationService")
    // Mixin's license, which comes with its classes; the name keeps it apart from the mod's own license.
    filesMatching("LICENSE.txt") {
        path = "META-INF/LICENSE_mixin.txt"
    }
}

tasks.named<RemapJarTask>("remapJar") {
    // Loom reads the compiled game test too, whose resources go into the same directory.
    mustRunAfter(tasks.named("processGametestResources"))
    inputFile.set(tasks.shadowJar.flatMap { it.archiveFile })
    archiveClassifier.set("")
}
