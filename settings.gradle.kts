pluginManagement {
    repositories {
        maven { url = uri("/home/z/my-project/local-maven") }
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        maven("https://maven.aliyun.com/repository/public") // fallback mirror for constrained networks
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("/home/z/my-project/local-maven") } // pre-fetched artifacts for constrained networks
        google()
        mavenCentral()
        maven("https://maven.aliyun.com/repository/public")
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
