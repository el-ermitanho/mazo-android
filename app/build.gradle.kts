plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// OTA (docs/actualizaciones): el CI pasa -PversionCodeCi=<commits de main> (ADR 0002) y la llave de
// publicación por variables de entorno (ADR 0001). Sin ellas, el build local sigue igual y el release
// queda SIN firmar: la llave de publicación nunca baja al PC.
val versionCodeCi = (findProperty("versionCodeCi") as String?)?.toIntOrNull()
val llaveRelease = System.getenv("RELEASE_KEYSTORE_PATH")?.takeIf { file(it).exists() }

// Arcanos UI: tema y recursos desde el submódulo (tema/arcanos-ui; git submodule update --init)
val arcanosUi = rootProject.file("tema/arcanos-ui/salidas/android")
androidComponents {
    onVariants { variante ->
        variante.sources.kotlin?.addStaticSourceDirectory(arcanosUi.path)
        variante.sources.res?.addStaticSourceDirectory(arcanosUi.resolve("res").path)
    }
}

android {
    namespace = "io.github.el_ermitanho.mazo"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.el_ermitanho.mazo"
        minSdk = 26
        targetSdk = 36
        versionCode = versionCodeCi ?: 5
        versionName = "0.3.0"
    }

    // El APK publicado (release) lo firma el CI con la llave de publicación (ver arriba).
    signingConfigs {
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
    implementation(libs.androidx.compose.ui.text.google.fonts)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
