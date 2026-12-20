import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

/**
 * Lê a API Key da TMDB do local.properties (que não é versionado) ou da variável de ambiente
 * TMDB_API_KEY (CI). A chave nunca fica no código.
 * No local.properties da raiz do projeto: TMDB_API_KEY=sua_chave_aqui
 *
 * Fica numa função (e não em vals soltos no script) para evitar o erro
 * "Overload resolution ambiguity" do compilador K2 em scripts .kts.
 */
fun readTmdbApiKey(): String {
    val localProperties = Properties()
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { localProperties.load(it) }

    // trim()/aspas: um espaço ou aspas sobrando invalidariam a chave na TMDB
    val key = (
        localProperties.getProperty("TMDB_API_KEY")
            ?: providers.environmentVariable("TMDB_API_KEY").orNull
            ?: ""
        ).trim().removeSurrounding("\"")

    when {
        key.isEmpty() -> logger.warn(
            "w: TMDB_API_KEY não configurada. Adicione TMDB_API_KEY=sua_chave no local.properties " +
                "(raiz do projeto). Sem ela, todas as chamadas à TMDB retornam 401."
        )
        key.startsWith("eyJ") -> logger.warn(
            "w: TMDB_API_KEY parece ser o 'Token de Leitura da API' (v4). " +
                "Use a 'Chave da API' (v3, 32 caracteres)."
        )
    }
    return key
}
val tmdbApiKey: String = localProperties.getProperty("d7d8e6338ae47392eacf2a6606330f8c")
    ?: providers.environmentVariable("d7d8e6338ae47392eacf2a6606330f8c").orNull
    ?: ""

android {
    namespace = "com.movieapp"
    // Compose 1.13 e Coil 3.7 exigem compileSdk 37.1 ou mais (versão menor da API 37)
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.movieapp"
        // Navigation 2.10 exige minSdk 24
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "TMDB_API_KEY", "\"${readTmdbApiKey()}\"")
        buildConfigField("String", "TMDB_BASE_URL", "\"https://api.themoviedb.org/3/\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Com o Kotlin embutido do AGP 9, kotlinOptions { } não existe mais.
// O jvmTarget passa a seguir compileOptions.targetCompatibility automaticamente.

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)

    // Compose BOM
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    debugImplementation(libs.androidx.ui.tooling)

    // Navigation
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Retrofit + OkHttp
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(platform(libs.okhttp.bom))
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.gson)

    // Coil 3 (o carregamento de imagens da rede agora é um artefato separado)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Testes unitários (JVM)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
