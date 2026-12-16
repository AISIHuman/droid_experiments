plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.newbcamera.camera2"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.newbcamera.camera2"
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
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-ktx:1.11.0")

    testImplementation("junit:junit:4.13.2")
}
