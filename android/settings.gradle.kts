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
plugins {
    // settings 플러그인은 버전 카탈로그를 읽을 수 없어 버전을 직접 적음
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "setive"
include(":app")
include(":core:domain")
include(":core:data")
include(":core:timer")
include(":core:designsystem")
include(":feature:workout")
include(":feature:routine")
include(":feature:exercise")
include(":feature:history")
include(":feature:settings")
