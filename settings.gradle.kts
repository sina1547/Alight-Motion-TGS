pluginManagement {
    repositories {
        // Resolve Kotlin Gradle plugin implementations directly from Maven Central.
        // This avoids relying on plugin-marker lookup when CI's Plugin Portal mirror
        // intermittently returns an unresolved marker for newly released Kotlin plugins.
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            when {
                requested.id.id == "org.jetbrains.kotlin.plugin.compose" ->
                    useModule("org.jetbrains.kotlin:compose-compiler-gradle-plugin:${requested.version}")
                requested.id.id.startsWith("org.jetbrains.kotlin.") ->
                    useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:${requested.version}")
            }
        }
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
