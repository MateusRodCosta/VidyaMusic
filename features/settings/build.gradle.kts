plugins {
    id("vidyamusic.android.library")
    id("vidyamusic.android.compose")
    id("vidyamusic.koin")
}

android {
    namespace = "com.mateusrodcosta.apps.vidyamusic.features.settings"

    defaultConfig {
        consumerProguardFiles("consumer-proguard-rules.pro")
    }
}

dependencies {
    api(libs.kotlinx.coroutines.core)

    api(libs.androidx.lifecycle.viewmodel)

    api(libs.koin.core.viewmodel)

    implementation(libs.androidx.compose.animation)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.material3)

    implementation(libs.lazycolumnscrollbar)
    implementation(libs.aboutlibraries.core)
    implementation(libs.aboutlibraries.compose.core)
    implementation(libs.aboutlibraries.compose.m3)

    api(projects.core)
    api(projects.domain)
    implementation(projects.features.shared)
}
