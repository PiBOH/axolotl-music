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

// The CVE-2026-114938 fix landed in Java 25 update 5 patch 1. `Runtime.Version`
// cannot express that: parsing "25.0.5.1" as a version means *patch* 1, which
// rejects the shipped "25.0.5+8" (same update, build 8) even though it carries
// the fix. The runtime string is parsed instead and the numbers are compared:
// any newer feature, or 25 update 5 patch 1 and above. Adoptium publishes the
// fix as "25.0.5.1+2" (four dotted numbers) and local builds report
// "25.0.5+8" (three plus a build), so both shapes are read.
val runtimeVersion = System.getProperty("java.runtime.version").orEmpty()
val runtimeMatch = Regex("""^(\d+(?:\.\d+)*)(?:\+(\d+))?""").find(runtimeVersion)
val runtimeDotted = runtimeMatch?.groupValues?.get(1).orEmpty().split('.').filter(String::isNotEmpty)
fun runtimePart(index: Int): Int = runtimeDotted.getOrNull(index)?.toIntOrNull() ?: 0
val jdkFeature = runtimePart(0)
val jdkUpdate = runtimePart(2)
// "25.0.5+8" stops at the update, so its patch is the build after the "+".
val jdkPatch =
    runtimeDotted.getOrNull(3)?.toIntOrNull()
        ?: runtimeMatch?.groupValues?.get(2)?.toIntOrNull()
        ?: 0
val jdkFixesCve =
    jdkFeature > 25 ||
        (jdkFeature == 25 && (jdkUpdate > 5 || (jdkUpdate == 5 && jdkPatch >= 1)))
require(jdkFixesCve) {
    "Java 25.0.5.1 or a newer Java is required to fix CVE-2026-114938 " +
        "(this build runs on $runtimeVersion). Update the Gradle JVM."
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
