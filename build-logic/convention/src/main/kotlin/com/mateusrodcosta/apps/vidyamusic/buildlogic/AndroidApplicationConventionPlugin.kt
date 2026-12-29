package com.mateusrodcosta.apps.vidyamusic.buildlogic

import com.android.build.api.artifact.SingleArtifact
import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.register

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.autonomousapps.dependency-analysis")
        pluginManager.apply("com.android.application")

        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            configureAutoLocaleFilters(this)
        }
        extensions.configure<ApplicationAndroidComponentsExtension> {
            onVariants { variant ->
                val taskName = "minify${variant.name.replaceFirstChar(Char::uppercaseChar)}JsonAssets"
                val minifyTask = tasks.register<MinifyJsonAssetsTask>(taskName)
                variant.artifacts.use(minifyTask)
                    .wiredWithDirectories(
                        MinifyJsonAssetsTask::inputDir,
                        MinifyJsonAssetsTask::outputDir,
                    )
                    .toTransform(SingleArtifact.ASSETS)
            }
        }
        configureCoreKtxConstraint()
    }
}
