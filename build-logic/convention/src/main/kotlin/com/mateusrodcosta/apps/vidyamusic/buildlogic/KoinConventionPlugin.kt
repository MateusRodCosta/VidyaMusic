package com.mateusrodcosta.apps.vidyamusic.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class KoinConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("io.insert-koin.compiler.plugin")

        fun addKoinDependencies(configurationName: String) {
            dependencies {
                add(configurationName, platform(libs.findLibrary("koin-bom").get()))
                add(configurationName, libs.findLibrary("koin-core").get())
                add(configurationName, libs.findLibrary("koin-annotations").get())
            }
        }

        pluginManager.withPlugin("com.android.application") {
            addKoinDependencies("implementation")
        }
        pluginManager.withPlugin("com.android.library") {
            addKoinDependencies("api")
        }
        pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
            addKoinDependencies("api")
        }
    }
}
