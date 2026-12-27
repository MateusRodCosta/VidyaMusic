package com.mateusrodcosta.apps.vidyamusic.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CommonExtension
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import java.io.File

private val LOCALE_QUALIFIER_REGEX = Regex("^(?:[a-z]{2,3}(?:-r[A-Z]{2})?|b\\+[a-zA-Z0-9+]+)$")
private val IGNORED_SCAN_DIRS = setOf(".git", ".gradle", ".idea", ".kotlin", ".artifacts", "build", "build-logic", "fastlane", "misc")

internal val Project.libs: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.configureKotlinAndroid(commonExtension: CommonExtension) {
    commonExtension.apply {
        compileSdk {
            version = release(37) {
                minorApiLevel = 2
            }
        }
        defaultConfig.minSdk = 28
    }

    extensions.configure<KotlinAndroidProjectExtension> {
        jvmToolchain(21)
        compilerOptions {
            languageVersion.set(KotlinVersion.KOTLIN_2_4)
        }
    }
}

internal fun Project.configureAutoLocaleFilters(applicationExtension: ApplicationExtension) {
    val discoveredLocales = linkedSetOf<String>()

    val resPropsText = providers.fileContents(
        layout.projectDirectory.file("src/main/res/resources.properties"),
    ).asText.orNull
    val unqualifiedLocale = resPropsText
        ?.lineSequence()
        ?.map(String::trim)
        ?.firstOrNull { it.startsWith("unqualifiedResLocale=") }
        ?.substringAfter('=')
        ?.trim()
    if (!unqualifiedLocale.isNullOrEmpty()) {
        val baseLang = unqualifiedLocale.substringBefore('-').substringBefore('_')
        if (baseLang.isNotEmpty()) {
            discoveredLocales += baseLang
        }
    }

    fun scanForResDirs(dir: File, depth: Int) {
        if (depth > 3 || !dir.isDirectory) return
        val resDir = dir.resolve("src/main/res")
        if (resDir.isDirectory) {
            resDir.listFiles()
                ?.asSequence()
                ?.filter { it.isDirectory && it.name.startsWith("values-") }
                ?.forEach { valuesDir ->
                    val qualifier = valuesDir.name.removePrefix("values-")
                    if (LOCALE_QUALIFIER_REGEX.matches(qualifier) && valuesDir.resolve("strings.xml").isFile) {
                        discoveredLocales += qualifier
                        if ("-r" in qualifier) {
                            discoveredLocales += qualifier.substringBefore("-r")
                        }
                    }
                }
        }
        dir.listFiles()
            ?.asSequence()
            ?.filter { it.isDirectory && it.name !in IGNORED_SCAN_DIRS && it.name != "src" }
            ?.forEach { child -> scanForResDirs(child, depth + 1) }
    }

    scanForResDirs(rootProject.layout.projectDirectory.asFile, depth = 0)

    if (discoveredLocales.isNotEmpty()) {
        @Suppress("UnstableApiUsage")
        applicationExtension.androidResources.localeFilters += discoveredLocales
    }
}

internal fun Project.configureCoreKtxConstraint() {
    dependencies {
        constraints {
            add("implementation", libs.findLibrary("androidx-core-ktx").get())
        }
    }
}

internal fun Project.configureKotlinJvm() {
    extensions.configure<KotlinJvmProjectExtension> {
        jvmToolchain(21)
        compilerOptions {
            languageVersion.set(KotlinVersion.KOTLIN_2_4)
        }
    }
}

internal fun Project.configureAndroidCompose(
    commonExtension: CommonExtension,
    bomConfiguration: String,
) {
    commonExtension.buildFeatures.compose = true
    dependencies {
        add(bomConfiguration, platform(libs.findLibrary("androidx-compose-bom").get()))
        add("implementation", libs.findLibrary("androidx-compose-ui-tooling-preview").get())
        add("debugImplementation", libs.findLibrary("androidx-compose-ui-tooling").get())
    }
}
