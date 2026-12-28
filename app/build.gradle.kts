// The Android app: thin Java around the Blood library that `../build.sh` puts in `build/blood`.
import java.util.Properties

plugins { id("com.android.application") }

// The key of the releases is kept outside the repository; without it a build is signed for trying out only.
val signing = Properties().apply {
    val kept = File(System.getProperty("user.home"), ".local/share/bloodbeat/signing.properties")
    if (kept.exists()) kept.inputStream().use { load(it) }
}

android {
    namespace = "app.bloodbeat"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.bloodbeat"
        minSdk = 30
        targetSdk = 36
        versionCode = 29
        versionName = "0.8-beta.13"
        ndk { abiFilters += "arm64-v8a" }
        manifestPlaceholders["label"] = "Bloodbeat"
    }
    sourceSets["main"].apply {
        manifest.srcFile("AndroidManifest.xml")
        java.srcDirs("java")
        res.srcDirs("res")
        assets.srcDirs("assets")
        jniLibs.srcDirs("build/blood")
    }
    if (!signing.isEmpty) signingConfigs.create("release") {
        storeFile = file(signing.getProperty("storeFile"))
        storePassword = signing.getProperty("storePassword")
        keyAlias = signing.getProperty("keyAlias")
        keyPassword = signing.getProperty("keyPassword")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard.pro")
            signingConfig = signingConfigs.getByName(if (signing.isEmpty) "debug" else "release")
        }
        // For trying against a fake YouTube on the computer: an app of its own, which asks 127.0.0.1 only. Never given out.
        create("fake") {
            initWith(getByName("release"))
            applicationIdSuffix = ".fake"
            versionNameSuffix = "-fake"
            manifestPlaceholders["label"] = "Bloodbeat fake"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
    // Where requests go: where they say, except in the `fake` build.
    listOf("release", "debug").forEach { sourceSets[it].java.srcDirs("wire/real") }
    sourceSets["fake"].java.srcDirs("wire/fake")
    // Android maps the letters from the app itself, which it cannot from a packed file.
    androidResources { noCompress += "ttf" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}

dependencies {
    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-session:1.11.2")
}
