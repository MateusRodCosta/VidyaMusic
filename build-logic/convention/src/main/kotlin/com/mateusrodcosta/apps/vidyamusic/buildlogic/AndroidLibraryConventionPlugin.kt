package com.mateusrodcosta.apps.vidyamusic.buildlogic

import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.variant.LibraryAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.autonomousapps.dependency-analysis")
        pluginManager.apply("com.android.library")

        extensions.configure<LibraryExtension> {
            configureKotlinAndroid(this)
        }
        extensions.configure<LibraryAndroidComponentsExtension> {
            beforeVariants { variantBuilder ->
                @Suppress("UnstableApiUsage")
                variantBuilder.deviceTests.values.forEach { it.enable = false }
            }
        }
        configureCoreKtxConstraint()
    }
}
