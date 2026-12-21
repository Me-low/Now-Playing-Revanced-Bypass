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
        versionCode = 2
        versionName = "2.0"
    }

    flavorDimensions += "platform"
    productFlavors {
        create("tidal") {
            dimension = "platform"
            applicationId = "com.aspiro.tidal"
            resValue("string", "app_name", "Tidal")
        }
        create("spotify") {
            dimension = "platform"
            applicationId = "com.spotify.music"
            resValue("string", "app_name", "Spotify")
        }
        create("deezer") {
            dimension = "platform"
            applicationId = "deezer.android.app"
            resValue("string", "app_name", "Deezer")
        }
        create("applemusic") {
            dimension = "platform"
            applicationId = "com.apple.android.music"
            resValue("string", "app_name", "Apple Music")
        }
        create("amazonmusic") {
            dimension = "platform"
            applicationId = "com.amazon.mp3"
            resValue("string", "app_name", "Amazon Music")
        }
        create("qobuz") {
            dimension = "platform"
            applicationId = "com.qobuz.music"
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
