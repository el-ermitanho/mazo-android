plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// OTA (docs/actualizaciones): el CI pasa -PversionCodeCi=<commits de main> (ADR 0002) y la llave de
// publicación por variables de entorno (ADR 0001). Sin ellas, el build local sigue igual y el release
// queda SIN firmar: la llave de publicación nunca baja al PC.
val versionCodeCi = (findProperty("versionCodeCi") as String?)?.toIntOrNull()
val llaveRelease = System.getenv("RELEASE_KEYSTORE_PATH")?.takeIf { file(it).exists() }

android {
    namespace = "com.davidsant7e.mazo" // paquete del código; el de la app (applicationId) es otro
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.el_ermitanho.mazo"
        minSdk = 26
        targetSdk = 36
        versionCode = versionCodeCi ?: 5
        versionName = "0.3.0"
    }

    // Llave de prueba compartida (firma/LEEME.md) para los builds debug del PC y del CI.
    // El APK publicado (release) lo firma el CI con la llave de publicación (ver arriba).
    signingConfigs {
        getByName("debug") {
            storeFile = rootProject.file("firma/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (llaveRelease != null) {
            create("release") {
                storeFile = file(llaveRelease)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            if (llaveRelease != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
