// NovaVault - root build configuration.
//
// NovaVault is a testnet-only demonstration wallet. It intentionally never
// enables mainnet transactions and never transmits secret material off device.
import com.android.build.gradle.LibraryExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ksp) apply false
}

// Robolectric fetches its android-all runtime from Maven on first use. Route
// that download through the official Maven Central mirror (override with the
// ROBOLECTRIC_REPO_URL env var) so unit tests keep working even when Maven
// Central rate-limits. Nothing is pinned to a machine-specific path. The
// optional ROBOLECTRIC_DEP_DIR env var additionally points at a fully
// pre-downloaded dependency directory for fully offline machines.
subprojects {
    plugins.withId("com.android.library") {
        configureRobolectricTestOptions()
    }
    plugins.withId("com.android.application") {
        configureRobolectricTestOptions()
    }
}

fun Project.configureRobolectricTestOptions() {
    extensions.configure<com.android.build.gradle.BaseExtension>("android") {
        testOptions {
            unitTests {
                all { test ->
                    test.systemProperty(
                        "robolectric.dependency.repo.url",
                        System.getenv("ROBOLECTRIC_REPO_URL")
                            ?: "https://maven-central.storage-download.googleapis.com/maven2",
                    )
                    System.getenv("ROBOLECTRIC_DEP_DIR")?.let { dir ->
                        test.systemProperty("robolectric.dependency.dir", dir)
                    }
                }
            }
        }
    }
}
