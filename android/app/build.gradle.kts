import java.security.MessageDigest
import org.gradle.api.attributes.java.TargetJvmEnvironment

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dependency.analysis)
}

val releaseVersion = providers.fileContents(
    rootProject.layout.projectDirectory.file("../version.txt")
).asText.get().trim()

// Android refuses an update whose code is not higher than before.
fun String.toVersionCode(): Int {
    val (major, minor, patch) = split(".").map(String::toInt)
    return major * 10_000 + minor * 100 + patch + 1
}

android {
    namespace = "io.github.shuretokki.momiji"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "io.github.shuretokki.momiji"
        minSdk = 26
        targetSdk = 37
        versionCode = releaseVersion.toVersionCode()
        versionName = releaseVersion
        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            optimization { enable = true }
        }
        create("offline") {
            initWith(getByName("release"))
            optimization {
                keepRules { files.add(file("translation.pro")) }
            }
        }
        create("preview") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".preview"
            isDebuggable = false
        }
        create("speed") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".speed"
            isDebuggable = false
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        aidl = false
        buildConfig = true
        shaders = false
    }

    sourceSets["main"].kotlin.directories.add("src/generated/kotlin")
    sourceSets["main"].assets.directories.add("src/generated/assets")
    listOf("release", "offline").forEach {
        sourceSets[it].manifest.srcFile(
            "src/updates/AndroidManifest.xml"
        )
        sourceSets[it].res.directories.add("src/updates/res")
    }
    listOf("debug", "offline").forEach {
        sourceSets[it].kotlin.directories.add("src/translation/kotlin")
        sourceSets[it].res.directories.add("src/translation/res")
    }
    listOf("release", "preview", "speed").forEach {
        sourceSets[it].kotlin.directories.add("src/standard/kotlin")
    }
    listOf("debug", "preview").forEach {
        sourceSets[it].kotlin.directories.add("src/gallery/kotlin")
        sourceSets[it].manifest.srcFile(
            "src/gallery/AndroidManifest.xml"
        )
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        checkDependencies = true
        lintConfig = file("lint.xml")
        disable +=
            setOf(
                "AndroidGradlePluginVersion",
                "GradleDependency",
                "NewerVersionAvailable"
            )
    }

    testOptions {
        screenshotTests.create("screenshotTest") {
            engineVersion = libs.versions.screenshot.get()
            targetVariants.add("debug")
            dependencies {
                implementation(
                    project.dependencies.platform(
                        libs.androidx.compose.bom
                    )
                )
                implementation(libs.androidx.compose.ui.tooling)
                implementation(libs.screenshot.api)
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    jvmToolchain(21)
    compilerOptions {
        allWarningsAsErrors = true
        extraWarnings = true
        progressiveMode = true
        freeCompilerArgs.add("-Xreturn-value-checker=full")
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.javascriptengine)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.webkit)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.jsoup)
    implementation(libs.kotlinx.coroutines.guava)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)
    listOf("debugImplementation", "offlineImplementation").forEach {
        add(it, libs.kotlinx.coroutines.play.services)
        add(it, libs.mlkit.translate)
    }
    lintChecks(libs.compose.lint.checks)
    detektPlugins(libs.compose.rules.detekt)
    testImplementation(libs.junit)
    testImplementation(libs.kotest.property)
    testImplementation(libs.mockwebserver)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestRuntimeOnly(libs.androidx.test.runner)
}

configurations.matching {
    it.name.endsWith("UnitTestCompileClasspath") ||
        it.name.endsWith("UnitTestRuntimeClasspath")
}.configureEach {
    attributes.attribute(
        TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
        objects.named(TargetJvmEnvironment.STANDARD_JVM)
    )
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    exclude { "generated" in it.file.invariantSeparatorsPath }
}

// without these inputs, gradle skips tests after a page edit.
tasks.withType<Test>().configureEach {
    inputs.files(
        "../../docs/android/parts.md",
        "../../test/samples/filters.json",
        "../../docs/android/motion.md",
        "../../docs/android/settings.md",
        "src/main/res/values/strings.xml",
        "src/main/kotlin"
    ).withPathSensitivity(PathSensitivity.RELATIVE)
}

// a removed or renamed sample would leave its old picture behind.
val clearScreenshots by tasks.registering(Delete::class) {
    delete("src/screenshotTestDefaultDebug/reference")
}
tasks.matching { it.name.startsWith("updateDebugScreenshotTest") }
    .configureEach { mustRunAfter(clearScreenshots) }

// its plugin compares every picture again, even with nothing changed.
tasks.matching { it.name == "testDebugScreenshotTestDefaultTestSuite" }
    .configureEach {
        val sources = files(
            fileTree("src") { exclude("test/**", "androidTest/**") },
            "build.gradle.kts",
            "../gradle/libs.versions.toml"
        )
        val passed = layout.buildDirectory.file("pictures-passed")
            .get().asFile

        fun state() = MessageDigest.getInstance("SHA-256").run {
            for (file in sources.files.sortedBy { it.path }) {
                update(file.path.toByteArray())
                update(file.readBytes())
            }
            digest().toHexString()
        }
        onlyIf("pictures or their sources changed") {
            !passed.exists() || passed.readText() != state()
        }
        doLast { passed.writeText(state()) }
    }

detekt {
    buildUponDefaultConfig = true
    config.setFrom(file("detekt.yml"))
}

tasks.matching { it.name == "lintDebug" }.configureEach {
    dependsOn("compileSpeedKotlin", "detektSpeed")
    dependsOn(":speed:assembleSpeed", ":speed:detektSpeed")
}

// okhttp's android build reads its domain list from app assets, which
// local unit tests cannot open.
configurations.matching { "UnitTest" in it.name }.configureEach {
    resolutionStrategy.dependencySubstitution {
        substitute(module("com.squareup.okhttp3:okhttp-android"))
            .using(module(libs.okhttp.jvm.get().toString()))
    }
}
