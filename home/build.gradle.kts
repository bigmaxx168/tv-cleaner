plugins {
    id("com.android.application")
}

// The TV home screen TV Cleaner installs over ADB. Built from the 0TV Home launcher
// (GPL-3.0, see NOTICE): plain Java, no Kotlin, so it stays a separate small app.
android {
    namespace = "com.gathin.tvhome"
    compileSdk = 36

    defaultConfig {
        // The code namespace stays com.gathin.tvhome; only the installed identity changes.
        applicationId = "dev.cleantv.home"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        debug {
            // Sideloaded over ADB, never published: the debug key installs over any debug build.
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += setOf("kotlin/**", "META-INF/*.version", "META-INF/*.kotlin_module", "DebugProbesKt.bin")
        }
    }
}

dependencies {
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.dynamicanimation:dynamicanimation:1.0.0")
}
