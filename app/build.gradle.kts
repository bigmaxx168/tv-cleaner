import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Release signing material lives in keystore.properties, which is git-ignored. Without that
// file the release variant still assembles, but the APK comes out unsigned and cannot be
// installed — a loud failure rather than a silently broken build.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "dev.cleantv"
    compileSdk = 36

    defaultConfig {
        applicationId = "dev.cleantv"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Shrinking is deliberately off: Kadb carries a Bouncy Castle provider that R8
            // mangles unless it is kept wholesale, and the saving is not worth the risk on a
            // 25 MB app that ships no third-party UI. Turn it on only with a device test.
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// The TV home screen TV Cleaner installs is built from :home and carried as an asset, so the
// phone app can push it to the TV over ADB without a second download. Each build type carries
// the launcher built the same way: a release app must not ship a debuggable launcher.
val copyHomeDebug by tasks.registering(Copy::class) {
    dependsOn(":home:assembleDebug")
    from(rootProject.layout.projectDirectory.file("home/build/outputs/apk/debug/home-debug.apk"))
    into(layout.buildDirectory.dir("generated/homeDebug"))
    rename { "home.apk" }
}

val copyHomeRelease by tasks.registering(Copy::class) {
    dependsOn(":home:assembleRelease")
    from(rootProject.layout.projectDirectory.file("home/build/outputs/apk/release/home-release.apk"))
    into(layout.buildDirectory.dir("generated/homeRelease"))
    rename { "home.apk" }
}

android.sourceSets["debug"].assets.directories += "build/generated/homeDebug"
android.sourceSets["release"].assets.directories += "build/generated/homeRelease"

// The pre-build tasks are created by AGP after this script is evaluated, so they are matched
// by name as they appear rather than looked up now.
tasks.configureEach {
    when (name) {
        "preDebugBuild" -> dependsOn(copyHomeDebug)
        "preReleaseBuild" -> dependsOn(copyHomeRelease)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("com.flyfishxu:kadb:2.1.4")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
