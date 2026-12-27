package com.mateusrodcosta.apps.vidyamusic.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.autonomousapps.dependency-analysis")
        pluginManager.apply("org.jetbrains.kotlin.jvm")

        configureKotlinJvm()
    }
}
