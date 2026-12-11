plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

kotlin {
    sourceSets {
        getByName("main") {
            kotlin.srcDir("../tgsstudio-source/app/src/main/kotlin")
            kotlin.include(
                "ir/sina/tgsstudio/AlightMotionXmlImporter.kt",
                "ir/sina/tgsstudio/AlightMotionXmlExporter.kt",
                "ir/sina/tgsstudio/AbsentMotionTgsInterop.kt",
            )
        }
    }
}

android {
    namespace = "ir.sina.tgsstudio.interop"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":document"))
    api(project(":parser"))
    api(project(":renderer"))
    api(project(":editor"))
    api(project(":export"))
}
