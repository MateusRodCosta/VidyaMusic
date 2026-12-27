plugins {
    id("vidyamusic.android.library")
    id("vidyamusic.android.compose")
    id("vidyamusic.koin")
}

android {
    namespace = "com.mateusrodcosta.apps.vidyamusic.features.playlist"

    defaultConfig {
        consumerProguardFiles("consumer-proguard-rules.pro")
    }
}

dependencies {
    api(libs.kotlinx.coroutines.core)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime.compose)
    api(libs.androidx.lifecycle.viewmodel)
    api(libs.androidx.window.core)

    api(libs.koin.core.viewmodel)

    implementation(libs.androidx.compose.animation)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    api(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive)

    implementation(libs.lazycolumnscrollbar)

    api(projects.domain)
    implementation(projects.features.shared)
}
