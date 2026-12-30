import com.android.build.api.dsl.ManagedVirtualDevice

plugins {
    id("vidyamusic.android.test")
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "com.mateusrodcosta.apps.vidyamusic.baselineprofile"

    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    targetProjectPath = ":app"

    val hostAbi = when (providers.systemProperty("os.arch").orNull) {
        "aarch64", "arm64" -> "arm64-v8a"
        else -> "x86_64"
    }

    @Suppress("UnstableApiUsage")
    testOptions.managedDevices.localDevices {
        // Rule 1: Latest API (37.0) with latest Pixel A series phone (Pixel 10a)
        create("pixel10aApi37") {
            device = "Pixel 10a"
            sdkVersion = 37
            systemImageSource = "google"
            testedAbi = hostAbi
            pageAlignment = ManagedVirtualDevice.PageAlignment.FORCE_16KB_PAGES
        }
        // Rule 2: Previous API in .0 minor (36.0) with latest Pixel tablet (Pixel Tablet)
        create("pixelTabletApi36") {
            device = "Pixel Tablet"
            sdkVersion = 36
            systemImageSource = "aosp-atd"
            testedAbi = hostAbi
        }
    }
}

baselineProfile {
    managedDevices += listOf("pixel10aApi37", "pixelTabletApi36")
    useConnectedDevices = false
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.espresso.core)
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
}
