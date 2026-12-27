plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dependency.analysis)
}

android {
    namespace = "io.github.shuretokki.sonnet.speed.benchmark"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] =
        true

    defaultConfig {
        minSdk = 29
        targetSdk = 37
        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        create("speed") { initWith(getByName("debug")) }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

androidComponents {
    beforeVariants { it.enable = it.buildType == "speed" }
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
    detektPlugins(libs.compose.rules.detekt)
    implementation(libs.androidx.benchmark.macro)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("app/detekt.yml"))
}
