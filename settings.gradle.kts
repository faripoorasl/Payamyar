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
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Robolectric-only mirror: Maven Central rate-limits this sandbox's
        // IP (HTTP 429 on jar HEADs), which kills the unit-test classpath
        // mid-download. Content-filtered so it can never serve anything
        // else (an unfiltered mirror 502s plugin markers and breaks the
        // whole build).
        maven("https://maven.aliyun.com/repository/public") {
            content { includeGroupByRegex("org\\.robolectric.*") }
        }
        mavenCentral()
    }
}

rootProject.name = "ClearSMS"
include(":app")
