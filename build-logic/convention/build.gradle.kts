plugins {
    `kotlin-dsl`
}

group = "com.mateusrodcosta.apps.vidyamusic.buildlogic"

kotlin {
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "vidyamusic.android.application"
            implementationClass = "com.mateusrodcosta.apps.vidyamusic.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "vidyamusic.android.library"
            implementationClass = "com.mateusrodcosta.apps.vidyamusic.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "vidyamusic.android.compose"
            implementationClass = "com.mateusrodcosta.apps.vidyamusic.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidTest") {
            id = "vidyamusic.android.test"
            implementationClass = "com.mateusrodcosta.apps.vidyamusic.buildlogic.AndroidTestConventionPlugin"
        }
        register("jvmLibrary") {
            id = "vidyamusic.jvm.library"
            implementationClass = "com.mateusrodcosta.apps.vidyamusic.buildlogic.JvmLibraryConventionPlugin"
        }
        register("koin") {
            id = "vidyamusic.koin"
            implementationClass = "com.mateusrodcosta.apps.vidyamusic.buildlogic.KoinConventionPlugin"
        }
    }
}
