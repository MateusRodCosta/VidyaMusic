plugins {
    alias(libs.plugins.dependency.analysis)
    alias(libs.plugins.jetbrains.kotlin.jvm) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.koin.compiler) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.aboutLibraries.android) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
}

dependencyAnalysis {
    structure {
        bundle("mockk") {
            primary("io.mockk:mockk")
            includeGroup("io.mockk")
        }
        bundle("compose-animation") {
            primary("androidx.compose.animation:animation")
            includeDependency("androidx.compose.animation:animation-core")
        }
        bundle("compose-foundation") {
            primary("androidx.compose.foundation:foundation")
            includeDependency("androidx.compose.foundation:foundation-layout")
        }
        bundle("compose-runtime") {
            primary("androidx.compose.runtime:runtime")
            includeDependency("androidx.compose.runtime:runtime-annotation")
        }
        bundle("compose-ui") {
            primary("androidx.compose.ui:ui")
            includeDependency("androidx.compose.ui:ui-geometry")
            includeDependency("androidx.compose.ui:ui-graphics")
            includeDependency("androidx.compose.ui:ui-text")
            includeDependency("androidx.compose.ui:ui-unit")
        }
    }
    issues {
        all {
            onAny {
                severity("fail")
            }
            onUnusedDependencies {
                exclude(
                    "androidx.compose.ui:ui-tooling-preview",
                    "androidx.compose.ui:ui-tooling",
                )
            }
        }
    }
}