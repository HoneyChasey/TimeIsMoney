plugins {
    alias(libs.plugins.android.application)
}

// Clé de release fournie par la CI (ou le shell). Sans elle, l'APK release reste non signé.
val keystoreFile = providers.environmentVariable("KEYSTORE_FILE").orNull

android {
    namespace = "com.example.timeismoney"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.timeismoney"
        minSdk = 31
        targetSdk = 37
        versionCode = providers.environmentVariable("VERSION_CODE").orNull?.toInt() ?: 1
        versionName = providers.environmentVariable("VERSION_NAME").orNull ?: "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreFile != null) create("release") {
            val password = providers.environmentVariable("KEYSTORE_PASSWORD").get()
            storeFile = file(keystoreFile)
            storePassword = password
            keyAlias = "timeismoney"
            keyPassword = password
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            // L'optimisation R8 du modèle faisait planter l'APK au lancement (IllegalAccessError).
            optimization {
                enable = false
            }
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
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}