plugins {
    id("vidyamusic.jvm.library")
    id("vidyamusic.koin")
}

dependencies {
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)

    api(projects.core)
}
