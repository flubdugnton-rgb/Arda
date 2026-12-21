plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "app.arda.homebutton"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.arda.homebutton"
        minSdk = 26
        targetSdk = 35
        // Arda Home reinstalls the helper only when the bundled one is newer: raise this only when the helper changes.
        versionCode = 1
        versionName = "1"
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("ARDA_KEYSTORE_FILE")
            if (!ks.isNullOrBlank()) {
                storeFile = file(ks)
                storePassword = System.getenv("ARDA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ARDA_KEY_ALIAS")
                keyPassword = System.getenv("ARDA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = if (System.getenv("ARDA_KEYSTORE_FILE").isNullOrBlank())
                signingConfigs.getByName("debug") else signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    testImplementation(libs.junit)
}
