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

    @Suppress("UnstableApiUsage")
    testOptions.managedDevices.localDevices {
        create("pixel10aApi37") {
            device = "Pixel 10a"
            sdkVersion = 37
            systemImageSource = "aosp"
        }
        create("pixelTabletApi36") {
            device = "Pixel Tablet"
            sdkVersion = 36
            systemImageSource = "aosp"
        }
    }
}

// This is the configuration block for the Baseline Profile plugin.
// You can specify to run the generators on managed devices or connected devices.
baselineProfile {
    managedDevices += "pixel10aApi37"
    managedDevices += "pixelTabletApi36"
    useConnectedDevices = false
}

dependencies {
    implementation(libs.androidx.benchmark.macro.junit4)
    implementation(libs.androidx.espresso.core)
    implementation(libs.androidx.junit)
    implementation(libs.androidx.uiautomator)
}

androidComponents {
    onVariants { v ->
        val artifactsLoader = v.artifacts.getBuiltArtifactsLoader()
        @Suppress("UnstableApiUsage")
        v.instrumentationRunnerArguments.put(
            "targetAppId",
            v.testedApks.map { artifactsLoader.load(it)?.applicationId },
        )
    }
}
