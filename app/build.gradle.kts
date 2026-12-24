plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.saerling.mallas"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.saerling.mallas"
        minSdk = 26
        targetSdk = 35
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "0.1.${System.getenv("GITHUB_RUN_NUMBER") ?: "0"}"
        resourceConfigurations += listOf("es")
        // Anuncio con recompensa: estos son los IDs de PRUEBA de Google (no pagan). Cámbialos por los de tu cuenta de AdMob.
        manifestPlaceholders["admobApp"] = "ca-app-pub-3940256099942544~3347511713"
        // Las compilaciones [prueba] pueden enseñar formas aún sin decidir; las publicadas, no
        buildConfigField("boolean", "MUESTRA", (System.getenv("MUESTRA") == "1").toString())
        buildConfigField("String", "ADMOB_RECOMPENSA", "\"ca-app-pub-3940256099942544/5224354917\"")
    }

    signingConfigs {
        // Llave fija para que cada APK nuevo se instale encima del anterior.
        create("mallas") {
            storeFile = file("../credentials/mallas.keystore")
            storePassword = "android"
            keyAlias = "mallas"
            keyPassword = "android"
        }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("mallas") }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("mallas")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { buildConfig = true; compose = true }
    androidResources { noCompress += listOf("woff2", "json") }
}

dependencies {
    // La página empaquetada hace los cálculos; la interfaz (Malla, barra, Ajustes, hojas) es nativa con Compose.
    implementation("androidx.core:core-ktx:1.13.1")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-ktx:1.9.3")
    // Gesto atrás predictivo en las hojas y en Ajustes (PredictiveBackHandler)
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    // El SDK de anuncios trae un Fragment viejo; este evita fallas con los selectores de archivos
    implementation("androidx.fragment:fragment-ktx:1.8.5")
}
