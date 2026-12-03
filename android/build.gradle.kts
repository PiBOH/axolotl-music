import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask

@Suppress("DSL_SCOPE_VIOLATION")
plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kotlin.ksp) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.protobuf) apply false
    alias(libs.plugins.sentry.android) apply false
    alias(libs.plugins.sentry.jvm) apply false
}

// The CVE-2026-114938 fix landed in Java 25 update 5 build 1. `Runtime.Version`
// cannot express that: parsing "25.0.5.1" as a version means *patch* 1, which
// rejects the shipped "25.0.5+8" (same update, build 8) even though it carries
// the fix. The runtime string is parsed instead and the numbers are compared:
// any newer feature, or 25 update 5 build 1 and above.
val runtimeNumbers = Regex("""^(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:\+(\d+))?""").find(
    System.getProperty("java.runtime.version").orEmpty(),
)
fun runtimeNumber(group: Int): Int = runtimeNumbers?.groupValues?.get(group)?.toIntOrNull() ?: 0
val jdkFeature = runtimeNumber(1)
val jdkUpdate = runtimeNumber(3)
val jdkBuild = runtimeNumber(4)
val jdkFixesCve =
    jdkFeature > 25 ||
        (jdkFeature == 25 && (jdkUpdate > 5 || (jdkUpdate == 5 && jdkBuild >= 1)))
require(jdkFixesCve) {
    "Java 25.0.5+1 or a newer Java is required to fix CVE-2026-114938 " +
        "(this build runs on ${System.getProperty("java.runtime.version")}). Update the Gradle JVM."
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")

    configure<KtlintExtension> {
        version.set("1.8.0")
        filter {
            exclude { element -> element.file.invariantSeparatorsPath.contains("/build/generated/") }
        }
    }

    tasks.withType<BaseKtLintCheckTask>().configureEach {
        exclude { element ->
            element.file.invariantSeparatorsPath.let { path ->
                path.contains("/build/generated/") || path.contains("/build/kspCaches/")
            }
        }
    }
}
