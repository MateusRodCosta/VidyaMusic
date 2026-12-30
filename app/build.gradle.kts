import com.mikepenz.aboutlibraries.plugin.DuplicateMode
import com.mikepenz.aboutlibraries.plugin.DuplicateRule
import java.util.Properties

plugins {
    id("vidyamusic.android.application")
    id("vidyamusic.android.compose")
    id("vidyamusic.koin")
    alias(libs.plugins.aboutLibraries.android)
    alias(libs.plugins.baselineprofile)
}

val keystoreProperties = providers.fileContents(
    rootProject.layout.projectDirectory.file("key.properties"),
).asText.orNull?.let { content ->
    Properties().apply {
        content.reader().use(::load)
    }
}

android {
    namespace = "com.mateusrodcosta.apps.vidyamusic"

    // Main portion of the version code, usually implies a versionName change
    val baseVersionCode = 23
    // Minor portion code of the version code, usually reserved for emergencies
    // Should only use values from 0 up to 9
    val minorVersionCode = 1
    // XXYZ, where XX is the baseVersionCode, Y is the minorVersionCode,
    // and Z is reserved for ABIs (which is unused, so it's always zero)
    val versionCodeVar = (baseVersionCode * 100) + (minorVersionCode * 10)

    val baseVersionName = "3.0.2a"
    val versionNameVar = "$baseVersionName-R"

    defaultConfig {
        applicationId = "com.mateusrodcosta.apps.vidyamusic"
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = versionCodeVar
        versionName = versionNameVar
    }

    signingConfigs {
        getByName("debug") {
            // Enable v3 signing only, also on debug builds
            enableV1Signing = false
            enableV2Signing = false
            enableV3Signing = true
        }

        if (keystoreProperties != null) {
            create("release") {
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")

                // Enable v3 signing only, which will be used on modern Android (9+)
                enableV1Signing = false
                enableV2Signing = false
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = true
            }
            proguardFiles("proguard-rules.pro")
            @Suppress("UnstableApiUsage")
            vcsInfo {
                include = false
            }

            signingConfig = if (keystoreProperties != null) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }

        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }

        // Workaround for androidx.baselineprofile 1.5.0 + AGP 9.3+ optimization DSL:
        // ensure nonMinifiedRelease disables optimization.enable so generated profiles are unobfuscated.
        create("nonMinifiedRelease") {
            initWith(getByName("release"))
            optimization {
                enable = false
            }
        }
    }

    androidResources {
        @Suppress("UnstableApiUsage")
        generateLocaleConfig = true
    }
    dependenciesInfo {
        // Disables dependency metadata when building APKs.
        // For https://gitlab.com/fdroid/fdroidserver/-/work_items/1056
        // Dependency Metadata Block is kept for Google Play Console's AABs
        includeInApk = false
    }
    packaging {
        resources {
            excludes += setOf(
                "DebugProbesKt.bin",
                "kotlin/*.kotlin_builtins",
                "kotlin/**/*.kotlin_builtins",
                "META-INF/**/LICENSE.txt",
                "META-INF/native-image/**",
                "META-INF/com/mikepenz/aboutlibraries-core/verification.properties",
            )
        }
    }
}

androidComponents {
    onVariants(selector().withBuildType("release")) { variant ->
        variant.packaging.resources.excludes.add("META-INF/*.version")
    }
}

aboutLibraries {
    library {
        mergePlatformArtifacts = true
        duplicationMode = DuplicateMode.MERGE
        duplicationRule = DuplicateRule.SIMPLE
    }
    export {
        excludeFields.addAll("Scm.connection", "Scm.developerConnection")
    }
}

baselineProfile {
    saveInSrc = true
    automaticGenerationDuringBuild = false
    // Keep release APK strictly Single-DEX (~26K methods < 64K limit) while keeping
    // Startup Profile generation (startup-prof.txt) and ART startup flags in baseline.prof intact.
    dexLayoutOptimization = false
}

dependencies {
    runtimeOnly(libs.androidx.profileinstaller)
    baselineProfile(projects.app.baselineprofile)

    implementation(libs.kotlinx.coroutines.core)
    runtimeOnly(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.core)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.window.core)

    implementation(libs.koin.core.viewmodel)
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.koin.compose.viewmodel)

    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    implementation(projects.core)
    implementation(projects.domain)
    implementation(projects.data)
    implementation(projects.features.shared)
    implementation(projects.features.playlist)
    implementation(projects.features.settings)
}
