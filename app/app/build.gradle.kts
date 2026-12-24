import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Configurado em `local.properties` (não versionado) ou por variáveis de ambiente.
// O padrão aponta para a máquina host vista pelo emulador Android (10.0.2.2).
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun configValue(property: String, env: String, fallback: String): String =
    (localProperties.getProperty(property) ?: System.getenv(env) ?: fallback).trim()

val apiBaseUrl = configValue("ehs.finances.apiBaseUrl", "EHS_FINANCES_API_BASE_URL", "http://10.0.2.2/")
// Client ID OAuth do Google (Web). Vazio oculta o botão de login com Google.
val googleClientId = configValue("ehs.finances.googleClientId", "EHS_FINANCES_GOOGLE_CLIENT_ID", "")
// Site do Finanças (contratação/gestão da assinatura). Vazio deriva da API + /app/finances/.
val siteBaseUrl = configValue("ehs.finances.siteBaseUrl", "EHS_FINANCES_SITE_BASE_URL", "")

android {
    namespace = "com.ehs.finances"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ehs.finances"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "API_BASE_URL", "\"${apiBaseUrl.replace("\"", "\\\"")}\"")
        buildConfigField("String", "GOOGLE_CLIENT_ID", "\"${googleClientId.replace("\"", "\\\"")}\"")
        buildConfigField("String", "SITE_BASE_URL", "\"${siteBaseUrl.replace("\"", "\\\"")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
