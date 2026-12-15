plugins {
    id("com.android.application")
}

android {
    namespace = "com.glasslauncher"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.djsubterrain.pinnaclelauncher"
        minSdk = 26
        targetSdk = 36
        versionCode = 129
        versionName = "0.39.2"
    }

    buildFeatures {
        buildConfig = true
    }

    // Two editions of the same app. "full" is the sideloaded build with the optional accessibility switch.
    // "play" has no accessibility service at all (Google Play does not allow launchers to use one).
    // The play edition gets its own id ending in .play so it can sit beside the full one for testing;
    // pass -PstoreBuild to build it under the real id for the store.
    flavorDimensions += "dist"
    productFlavors {
        create("full") {
            dimension = "dist"
            buildConfigField("boolean", "PLAY", "false")
        }
        create("play") {
            dimension = "dist"
            buildConfigField("boolean", "PLAY", "true")
            if (!project.hasProperty("storeBuild")) {
                applicationIdSuffix = ".play"
            }
        }
    }

    // Every build is signed with one fixed key, so each version installs over the last one.
    // The key is NOT in the repository: the build server supplies it through these environment variables
    // (stored as GitHub secrets). Without them the build uses Android's own throwaway debug key.
    signingConfigs {
        val keystorePath = System.getenv("PINNACLE_KEYSTORE")
        if (keystorePath != null && file(keystorePath).exists()) {
            getByName("debug") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("PINNACLE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("PINNACLE_KEY_ALIAS")
                keyPassword = System.getenv("PINNACLE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // a debuggable app runs noticeably slower, so the build GitHub makes is not marked debuggable
            isDebuggable = false
            // drop unused code and optimise the rest (names are kept so crash logs stay readable)
            isMinifyEnabled = true
            // drop unused resources too (the settings icons are kept by res/raw/keep.xml)
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// No third-party dependencies.
