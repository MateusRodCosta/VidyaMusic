plugins {
    id("vidyamusic.android.library")
    id("vidyamusic.android.compose")
}

android {
    namespace = "com.mateusrodcosta.apps.vidyamusic.features.shared"

    defaultConfig {
        consumerProguardFiles("consumer-proguard-rules.pro")
    }
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    implementation(libs.androidx.core)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    api(libs.androidx.window.core)

    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    api(libs.androidx.compose.material3)

    api(projects.core)
}
