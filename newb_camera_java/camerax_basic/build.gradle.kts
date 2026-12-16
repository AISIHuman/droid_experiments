plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.newbcamerajava.camerax"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.newbcamerajava.camerax"
        minSdk = 29 // Android 10: MediaStore needs no storage permission
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.core:core:1.17.0")
    implementation("androidx.activity:activity:1.11.0")

    // CameraX: one version for all parts.
    val cameraX = "1.6.2"
    implementation("androidx.camera:camera-camera2:$cameraX")
    implementation("androidx.camera:camera-lifecycle:$cameraX")
    implementation("androidx.camera:camera-view:$cameraX")
}
