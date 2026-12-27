plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.detekt) apply false
}

val ktlint =
    configurations.create("ktlint") {
        attributes {
            attribute(
                Category.CATEGORY_ATTRIBUTE,
                objects.named(Category.LIBRARY)
            )
            attribute(
                Bundling.BUNDLING_ATTRIBUTE,
                objects.named(Bundling.EXTERNAL)
            )
            attribute(
                TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
                objects.named(TargetJvmEnvironment.STANDARD_JVM)
            )
            attribute(
                Usage.USAGE_ATTRIBUTE,
                objects.named(Usage.JAVA_RUNTIME)
            )
        }
    }

dependencies {
    add(ktlint.name, libs.ktlint.cli)
}

mapOf(
    "ktlintCheck" to emptyList(),
    "ktlintFormat" to listOf("--format")
).forEach { (name, options) ->
    tasks.register<JavaExec>(name) {
        group = "verification"
        classpath = ktlint
        mainClass = "io.github.ktlint.core.Main"
        args(
            options +
                listOf(
                    "**/*.kt",
                    "**/*.kts",
                    "!**/build/**",
                    "!**/generated/**"
                )
        )
    }
}
