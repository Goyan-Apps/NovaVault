pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Official Maven Central mirror first: same artifacts, kinder rate limits.
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
    }
}

rootProject.name = "NovaVault"

include(":app")
include(":core:common")
include(":core:ui")
include(":core:database")
include(":core:security")
include(":core:network")
include(":core:blockchain")
include(":feature:wallet")
include(":feature:home")
include(":feature:assets")
include(":feature:markets")
include(":feature:activity")
include(":feature:settings")
include(":feature:balance-studio")
include(":feature:icon-studio")
