package com.mateusrodcosta.apps.vidyamusic.baselineprofile

import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Benchmarks cold app startup ([StartupTimingMetric]) and scroll/player UI frame performance
 * ([FrameTimingMetric]) with and without Baseline Profiles.
 *
 * Run on a physical device with:
 * ```
 * ./gradlew :app:baselineprofile:connectedBenchmarkReleaseAndroidTest
 * ```
 */
@RunWith(AndroidJUnit4::class)
@LargeTest
class StartupBenchmarks {

    @get:Rule
    val rule = MacrobenchmarkRule()

    private fun targetPackageName(): String =
        InstrumentationRegistry.getArguments().getString("targetAppId")
            ?: throw Exception("targetAppId not passed as instrumentation runner arg")

    @Test
    fun startupCompilationNone() =
        benchmarkStartup(CompilationMode.None())

    @Test
    fun startupCompilationBaselineProfiles() =
        benchmarkStartup(CompilationMode.Partial(BaselineProfileMode.Require))

    @Test
    fun scrollAndPlayerCompilationNone() =
        benchmarkScrollAndPlayer(CompilationMode.None())

    @Test
    fun scrollAndPlayerCompilationBaselineProfiles() =
        benchmarkScrollAndPlayer(CompilationMode.Partial(BaselineProfileMode.Require))

    private fun benchmarkStartup(compilationMode: CompilationMode) {
        val packageName = targetPackageName()
        rule.measureRepeated(
            packageName = packageName,
            metrics = listOf(StartupTimingMetric()),
            compilationMode = compilationMode,
            startupMode = StartupMode.COLD,
            iterations = 10,
            setupBlock = {
                grantNotificationPermission(packageName)
                pressHome()
            },
            measureBlock = {
                startActivityAndWait()
                waitForAsyncContent()
            },
        )
    }

    private fun benchmarkScrollAndPlayer(compilationMode: CompilationMode) {
        val packageName = targetPackageName()
        rule.measureRepeated(
            packageName = packageName,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = compilationMode,
            startupMode = StartupMode.WARM,
            iterations = 5,
            setupBlock = {
                grantNotificationPermission(packageName)
                pressHome()
                startActivityAndWait()
                waitForAsyncContent()
            },
            measureBlock = {
                scrollRosterJourney()
                playRandomTrackJourney()
                interactWithMiniplayerJourney()
                miniToFullPlayerJourney()
                interactWithFullPlayerJourney()
                collapseFullPlayerJourney()
            },
        )
    }
}
