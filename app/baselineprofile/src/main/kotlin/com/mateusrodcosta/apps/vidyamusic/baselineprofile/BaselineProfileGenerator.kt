package com.mateusrodcosta.apps.vidyamusic.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates both a Startup Profile (for DEX layout optimization) and a full Baseline Profile
 * covering VidyaMusic's core user journeys.
 *
 * Run with:
 * ```
 * ./gradlew :app:generateReleaseBaselineProfile
 * ```
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() {
        val packageName = InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: throw Exception("targetAppId not passed as instrumentation runner arg")

        // 1. Startup Profile Collection
        // Captures code needed for the app to reach its first full frame.
        rule.collect(
            packageName = packageName,
            includeInStartupProfile = true,
            maxIterations = 3,
        ) {
            grantNotificationPermission(packageName)

            pressHome()
            startActivityAndWait()
            waitForAsyncContent()
        }

        // 2. Critical User Journeys (CUJs) Collection
        // Captures code used during common interactions to prevent runtime jank.
        rule.collect(
            packageName = packageName,
            includeInStartupProfile = false,
            maxIterations = 8,
        ) {
            grantNotificationPermission(packageName)

            pressHome()
            startActivityAndWait()

            waitForAsyncContent()
            scrollRosterJourney()
            playRandomTrackJourney()
            interactWithMiniplayerJourney()
            miniToFullPlayerJourney()
            interactWithFullPlayerJourney()
            collapseFullPlayerJourney()
        }
    }
}
