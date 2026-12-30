package com.mateusrodcosta.apps.vidyamusic.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates both a Startup Profile (`startup-prof.txt`, for R8 DEX layout optimization) and a
 * full Baseline Profile (`baseline-prof.txt`, for ART install-time AOT compilation) covering
 * VidyaMusic's core user journeys across configured Gradle Managed Devices.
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

    /**
     * Collects only the cold-launch critical path up to initial content display so startup
     * classes stay compact and fit inside primary `classes.dex`.
     */
    @Test
    fun generateStartupProfile() {
        val packageName = targetPackageName()

        rule.collect(
            packageName = packageName,
            maxIterations = 8,
            stableIterations = 2,
            includeInStartupProfile = true,
        ) {
            grantNotificationPermission(packageName)

            pressHome()
            startActivityAndWait()
            waitForAsyncContent()
        }
    }

    /**
     * Collects runtime Critical User Journeys (roster scrolling, playback, miniplayer, and
     * full-screen player interactions) to prevent runtime jank.
     */
    @Test
    fun generateBaselineProfile() {
        val packageName = targetPackageName()

        rule.collect(
            packageName = packageName,
            maxIterations = 8,
            stableIterations = 2,
            includeInStartupProfile = false,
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
