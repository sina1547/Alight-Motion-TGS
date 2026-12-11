plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ir.sina.tgsstudio"
    compileSdk = 37

    defaultConfig {
        minSdk = 24
        // Library modules do not receive VERSION_NAME automatically.
        // Keep this aligned with tgsstudio-source/app's versionName.
        buildConfigField("String", "VERSION_NAME", "\"0.43.6\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("main") {
            kotlin.directories += "../tgsstudio-source/app/src/main/kotlin"
            res.directories += "../tgsstudio-source/app/src/main/res"
        }
    }
}

dependencies {
    api(project(":document"))
    api(project(":parser"))
    api(project(":renderer"))
    api(project(":editor"))
    api(project(":export"))

    implementation("com.airbnb.android:lottie:6.6.7")
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-video:7.1.7")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
}
