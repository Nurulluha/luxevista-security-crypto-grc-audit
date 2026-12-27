plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.luxevistaresort"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.luxevistaresort"
        minSdk = 26 // Raised from 21: enables PBKDF2WithHmacSHA256 & java.time.LocalDate
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true // Enabled for R8/ProGuard shrinking & obfuscation (verify keep rules before release)
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.legacy.support.v4)
    implementation(libs.recyclerview)
    // implementation(libs.room.runtime.android) // Removed: unused (DBHelper uses SQLiteOpenHelper)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}