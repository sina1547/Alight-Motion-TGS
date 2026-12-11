plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ir.sina.tgsstudio.interop"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
    }

    sourceSets {
        getByName("main") {
            java.srcDir("../tgsstudio-source/app/src/main/kotlin")
            java.include(
                "ir/sina/tgsstudio/AlightMotionXmlImporter.kt",
                "ir/sina/tgsstudio/AlightMotionXmlExporter.kt",
                "ir/sina/tgsstudio/AbsentMotionTgsInterop.kt",
            )
        }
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
