// App de ejemplo "Cliente de pedidos" (semana 8).
// Demuestra que otra aplicación puede leer los pedidos de PizzeriaApp a
// través de su Content Provider, pidiendo el permiso LEER_PEDIDOS.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.pizzeriaapp.cliente"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.pizzeriaapp.cliente"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.core.ktx)
}
