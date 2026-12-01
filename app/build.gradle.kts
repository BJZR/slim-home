import com.android.build.OutputFile
import com.android.build.gradle.api.ApkVariantOutput

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

private const val BASE_VERSION_CODE = 1

android {
    namespace = "com.slimhome.launcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.slimhome.launcher"
        minSdk = 23
        targetSdk = 35
        versionCode = BASE_VERSION_CODE
        versionName = "1.0.0"
        resourceConfigurations += listOf("en", "es")
    }

    // Un APK universal + uno por cada ABI. El código es 100 % Kotlin/Java,
    // así que el universal funciona en todas las arquitecturas.
    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = true
        }
    }

    // versionCode distinto por ABI para que Google/Android pueda actualizar
    // correctamente cualquiera de las variantes.
    applicationVariants.all { variant ->
        variant.outputs.all { output ->
            val abi = (output as? ApkVariantOutput)?.getFilter(OutputFile.ABI)
            val abiCode = when (abi) {
                "armeabi-v7a" -> 1
                "arm64-v8a" -> 2
                "x86" -> 3
                "x86_64" -> 4
                else -> 0 // universal
            }
            (output as? ApkVariantOutput)?.versionCodeOverride = BASE_VERSION_CODE * 10 + abiCode
        }
    }

    signingConfigs {
        create("release") {
            val keystore = System.getenv("SLIM_KEYSTORE")
            if (!keystore.isNullOrEmpty()) {
                storeFile = file(keystore)
                storePassword = System.getenv("SLIM_STORE_PASSWORD") ?: ""
                keyAlias = System.getenv("SLIM_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("SLIM_KEY_PASSWORD") ?: ""
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (!System.getenv("SLIM_KEYSTORE").isNullOrEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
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

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
}
