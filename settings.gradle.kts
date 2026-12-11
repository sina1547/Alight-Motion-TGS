pluginManagement {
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
rootProject.name = "AbsentMotion"
include(":app", ":document", ":parser", ":renderer", ":editor", ":export")
project(":document").projectDir = file("vendor/tgsstudio/document")
project(":parser").projectDir = file("vendor/tgsstudio/parser")
project(":renderer").projectDir = file("vendor/tgsstudio/renderer")
project(":editor").projectDir = file("vendor/tgsstudio/editor")
project(":export").projectDir = file("vendor/tgsstudio/export")
project(":app").projectDir = file("android")
