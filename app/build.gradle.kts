plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.hattel.usbtest"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.hattel.usbtest"
        minSdk = 23
        targetSdk = 28
        versionCode = 9
        versionName = "1.8-atmega16-offline-lab"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin {
    jvmToolchain(17)
}
dependencies {
    implementation("com.github.mik3y:usb-serial-for-android:3.8.1")
    testImplementation("junit:junit:4.13.2")
}
