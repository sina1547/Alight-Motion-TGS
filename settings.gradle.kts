pluginManagement {
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id.startsWith("org.jetbrains.kotlin.") &&
                requested.id.id != "org.jetbrains.kotlin.plugin.compose") {
                useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:${requested.version}")
            }
        }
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
rootProject.name = "TGS Motion"
include(":app", ":document", ":parser", ":renderer", ":editor", ":export", ":tgsstudio-interop", ":tgsstudio-app")
project(":app").projectDir = file("android")
project(":document").projectDir = file("tgsstudio-source/document")
project(":parser").projectDir = file("tgsstudio-source/parser")
project(":renderer").projectDir = file("tgsstudio-source/renderer")
project(":editor").projectDir = file("tgsstudio-source/editor")
project(":export").projectDir = file("tgsstudio-source/export")
project(":tgsstudio-app").projectDir = file("tgsstudio-source/app")
project(":tgsstudio-interop").projectDir = file("tgsstudio-interop")
