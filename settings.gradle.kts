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
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Local testing of in-flight voice-message / voice-message-audio builds before they're
        // published to Central. mavenLocal() is checked first so a `publishToMavenLocal` of
        // 0.3.1 resolves here; on CI / for end users it's harmless (the artifacts are also on
        // Central once released).
        mavenLocal()
        mavenCentral()
    }
}

rootProject.name = "prompt-bar"

include(":prompt-bar")
include(":prompt-bar-voice")
include(":sample:composeApp")
include(":sample:androidApp")
include(":sample:desktopApp")
include(":sample:webApp")
// iOS sample is a standalone Xcode project — not a Gradle module.
