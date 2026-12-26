plugins {
    id("com.google.dagger.hilt.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.ian.dailyques"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.ian.dailyques"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        // LiteRT-LM bisa dikompilasi dengan Kotlin lebih baru dari proyek ini.
        freeCompilerArgs += "-Xskip-metadata-version-check"
    }
}
dependencies {
    implementation("com.google.ai.edge.litertlm:litertlm-android:latest.release")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.glance:glance-appwidget:1.1.1")
    implementation("com.google.mlkit:image-labeling:17.0.9")
    implementation("androidx.health.connect:connect-client:1.1.0-alpha11")
    implementation("dev.chrisbanes.haze:haze:1.1.1")
    implementation("androidx.core:core-splashscreen:1.0.1")
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")
    implementation("com.google.dagger:hilt-android:2.52")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("nl.dionsegijn:konfetti-compose:2.0.4")
    implementation("com.airbnb.android:lottie-compose:6.6.2")
    implementation("com.kizitonwose.calendar:compose:2.6.1")
    implementation("com.patrykandpatrick.vico:compose-m3:2.0.0")
    ksp("com.google.dagger:hilt-compiler:2.52")
    implementation("androidx.room:room-runtime:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
}
