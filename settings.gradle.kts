pluginManagement {
    // Resolve the Kotlin Compose compiler implementation directly from Maven
    // Central. This avoids relying on the Gradle Plugin Portal marker lookup,
    // which has been failing in the release runner for Kotlin 2.5.0.
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "org.jetbrains.kotlin.plugin.compose") {
                useModule("org.jetbrains.kotlin:compose-compiler-gradle-plugin:${requested.version}")
            }
        }
    }
    repositories {
        google()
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
rootProject.name = "TGS Motion"
include(":app", ":document", ":parser", ":renderer", ":editor", ":export", ":tgsstudio-interop")
project(":app").projectDir = file("android")
project(":document").projectDir = file("tgsstudio-source/document")
project(":parser").projectDir = file("tgsstudio-source/parser")
project(":renderer").projectDir = file("tgsstudio-source/renderer")
project(":editor").projectDir = file("tgsstudio-source/editor")
project(":export").projectDir = file("tgsstudio-source/export")
project(":tgsstudio-interop").projectDir = file("tgsstudio-interop")
