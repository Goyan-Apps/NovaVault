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

// Robolectric downloads its android-all runtime from Maven on first use; keep
// the cache inside the workspace so repeated CI runs stay hermetic.
subprojects {
    plugins.withId("com.android.library") {
        extensions.configure<LibraryExtension>("android") {
            testOptions {
                unitTests {
                    all { test ->
                        test.systemProperty(
                            "robolectric.dependency.dir",
                            System.getenv("ROBOLECTRIC_CACHE_DIR") ?: "/home/z/my-project/.robolectric",
                        )
                    }
                }
            }
        }
    }
}
