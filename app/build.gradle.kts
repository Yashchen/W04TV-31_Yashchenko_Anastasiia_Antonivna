plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "ua.kpi.powerquality"
    compileSdk = 36

    defaultConfig {
        applicationId = "ua.kpi.powerquality"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions { jvmTarget = "17" }

    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    implementation(project(":core:quality"))

    implementation(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)

    // Навігація між composable-екранами.
    implementation(libs.navigation.compose)

    // MVVM та реактивне отримання стану у Compose.
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)

    // Локальне сховище Room; KSP генерує реалізацію DAO.
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Retrofit та обробка JSON
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.gson)

// HTTP-клієнт та Interceptor для токена
    implementation(libs.okhttp)

// Локальне збереження токена
    implementation(libs.datastore.preferences)

    // Явно фіксуємо Core KTX на лінійці, сумісній із compileSdk 36 та AGP 8.13.x.
    implementation(libs.androidx.core)
    implementation(libs.androidx.core.ktx)
    constraints {
        implementation("androidx.core:core:1.17.0") {
            version { strictly("1.17.0") }
        }
        implementation("androidx.core:core-ktx:1.17.0") {
            version { strictly("1.17.0") }
        }
    }

    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.junit)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
}
