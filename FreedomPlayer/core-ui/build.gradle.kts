plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.freedom.player.core.ui"
    compileSdk = 34

    defaultConfig { minSdk = 24 }
    
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.0.4")
    implementation(platform("androidx.compose:compose-bom:2023.08.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    // Lightweight (just vector icon data, not the full Material component library) —
    // used for the handful of icons Next Player itself doesn't have (it has no
    // cast/search/hamburger-menu/three-dot/filter feature to have drawn one for):
    // Menu, Search, MoreVert, Tune, FastForward, FastRewind.
    implementation("androidx.compose.material:material-icons-core")
    // Cast specifically lives only in the extended set, not core — pulled in just for
    // that one icon (FCast button) since Next Player has no cast feature to reference.
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("com.google.zxing:core:3.5.3")
    implementation(project(":core-data"))
    implementation(project(":core-network"))
}
