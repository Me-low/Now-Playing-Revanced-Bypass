plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.melow.tidalbridge"
    compileSdk = 36

    defaultConfig {
        minSdk = 29
        targetSdk = 36
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "2.0"
    }

    buildFeatures {
        buildConfig = true
    }

    signingConfigs {
        create("shared") {
            storeFile = file("tidalbridge.jks")
            storePassword = "tidalbridge"
            keyAlias = "tidalbridge"
            keyPassword = "tidalbridge"
        }
    }
    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("shared")
        }
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("shared")
        }
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }

    flavorDimensions += "platform"
    productFlavors {
        create("tidal") {
            dimension = "platform"
            applicationId = "com.aspiro.tidal"
            buildConfigField("String", "PLATFORM", "\"tidal\"")
            resValue("string", "app_name", "Tidal")
        }
        create("spotify") {
            dimension = "platform"
            applicationId = "com.spotify.music"
            buildConfigField("String", "PLATFORM", "\"spotify\"")
            resValue("string", "app_name", "Spotify")
        }
        create("deezer") {
            dimension = "platform"
            applicationId = "deezer.android.app"
            buildConfigField("String", "PLATFORM", "\"deezer\"")
            resValue("string", "app_name", "Deezer")
        }
        create("applemusic") {
            dimension = "platform"
            applicationId = "com.apple.android.music"
            buildConfigField("String", "PLATFORM", "\"applemusic\"")
            resValue("string", "app_name", "Apple Music")
        }
        create("amazonmusic") {
            dimension = "platform"
            applicationId = "com.amazon.mp3"
            buildConfigField("String", "PLATFORM", "\"amazonmusic\"")
            resValue("string", "app_name", "Amazon Music")
        }
        create("qobuz") {
            dimension = "platform"
            applicationId = "com.qobuz.music"
            buildConfigField("String", "PLATFORM", "\"qobuz\"")
            resValue("string", "app_name", "Qobuz")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
