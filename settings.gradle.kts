pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        maven("https://maven-central.storage-download.googleapis.com/maven2") // official Maven Central mirror fallback
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven-central.storage-download.googleapis.com/maven2") // official Maven Central mirror fallback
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
