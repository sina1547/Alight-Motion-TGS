plugins {
    id("com.android.library")
}

val syncTgsStudioInteropSources = tasks.register<Sync>("syncTgsStudioInteropSources") {
    from("../tgsstudio-source/app/src/main/kotlin") {
        include(
            "ir/sina/tgsstudio/AlightMotionXmlImporter.kt",
            "ir/sina/tgsstudio/AlightMotionXmlExporter.kt",
            "ir/sina/tgsstudio/AnimationKeyframeWindow.kt",
            "ir/sina/tgsstudio/TgsMotionInterop.kt",
            "ir/sina/tgsstudio/TrimNormalizer.kt",
            "ir/sina/tgsstudio/ui/LottieFrameRenderer.kt",
        )
    }
    into(layout.buildDirectory.dir("generated/tgsstudio-interop/kotlin"))
}

android {
    namespace = "ir.sina.tgsstudio.interop"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
    }

    sourceSets {
        getByName("main") {
            kotlin.directories.add(layout.buildDirectory.dir("generated/tgsstudio-interop/kotlin").get().asFile.absolutePath)
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

tasks.configureEach {
    if (name.startsWith("compile") && name.endsWith("Kotlin")) {
        dependsOn(syncTgsStudioInteropSources)
    }
}

dependencies {
    api(project(":document"))
    api(project(":parser"))
    api(project(":renderer"))
    api(project(":editor"))
    api(project(":export"))
    implementation("com.airbnb.android:lottie:6.6.7")
}
