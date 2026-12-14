pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Sahl"
include(":app")
include(":baselineprofile")
include(":core:common")
include(":core:feature-api")
include(":core:datastore")
include(":core:notifications")
include(":core:ui")
include(":feature:todo")
include(":feature:budget")
include(":feature:counter")
include(":feature:countdown")
include(":feature:notes")
include(":feature:shopping")
include(":feature:habits")
include(":feature:debts")
include(":feature:timer")
include(":feature:subscriptions")
