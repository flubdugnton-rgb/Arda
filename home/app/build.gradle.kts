import org.gradle.api.file.DirectoryProperty

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.arda.home"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.arda.home"
        minSdk = 26
        targetSdk = 35
        // CI sets these from the release tag (scripts/version-from-tag.sh); local builds use the defaults.
        versionCode = System.getenv("ARDA_VERSION_CODE")?.toIntOrNull() ?: 1
        versionName = System.getenv("ARDA_VERSION_NAME")?.takeIf { it.isNotBlank() } ?: "0.1.0"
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
    buildFeatures { compose = true }
    testOptions { unitTests.isReturnDefaultValues = true }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.activity.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.json) // android.jar only has stubs of org.json
}

/** Copies the release build of the Home button helper into Arda Home's assets, so Arda can install it on the TV. */
abstract class BundleHomeButton : DefaultTask() {
    @get:InputFiles abstract val apkDir: DirectoryProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction fun run() {
        val apk = apkDir.get().asFile.listFiles { f -> f.extension == "apk" }?.singleOrNull()
            ?: throw GradleException("Home button helper APK not found in ${apkDir.get().asFile}")
        val out = outputDir.get().asFile
        out.deleteRecursively(); out.mkdirs()
        apk.copyTo(File(out, "homebutton.apk"), overwrite = true)
    }
}

val bundleHomeButton = tasks.register<BundleHomeButton>("bundleHomeButton") {
    dependsOn(":homebutton:assembleRelease")
    apkDir.set(project(":homebutton").layout.buildDirectory.dir("outputs/apk/release"))
}

androidComponents {
    onVariants { variant ->
        variant.sources.assets?.addGeneratedSourceDirectory(bundleHomeButton, BundleHomeButton::outputDir)
    }
}
