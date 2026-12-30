package com.mateusrodcosta.apps.vidyamusic.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

private const val DEFAULT_TARGET_PACKAGE = "com.mateusrodcosta.apps.vidyamusic"
private const val NETWORK_CONTENT_TIMEOUT_MS = 15_000L
private const val UI_TIMEOUT_MS = 5_000L
private const val IDLE_TIMEOUT_MS = 2_000L
private const val AUDIO_SETTLE_MS = 1_500L

internal fun targetPackageName(): String {
    val args = InstrumentationRegistry.getArguments()
    return args.getString("targetAppId")
        ?: args.getString("androidx.benchmark.targetPackageName")
        ?: DEFAULT_TARGET_PACKAGE
}

internal fun MacrobenchmarkScope.grantNotificationPermission(packageName: String) {
    device.executeShellCommand("pm grant $packageName android.permission.POST_NOTIFICATIONS")
}

internal fun MacrobenchmarkScope.waitForAsyncContent() {
    check(device.wait(Until.hasObject(By.res("roster")), NETWORK_CONTENT_TIMEOUT_MS)) {
        "roster not found within ${NETWORK_CONTENT_TIMEOUT_MS}ms"
    }
    check(device.wait(Until.hasObject(By.res("track_item")), NETWORK_CONTENT_TIMEOUT_MS)) {
        "track_item not loaded within ${NETWORK_CONTENT_TIMEOUT_MS}ms"
    }
    device.waitForIdle(IDLE_TIMEOUT_MS)
}

internal fun MacrobenchmarkScope.scrollRosterJourney() {
    val roster = device.wait(Until.findObject(By.res("roster")), UI_TIMEOUT_MS)
        ?: error("roster not found")
    roster.setGestureMargin(device.displayWidth / 5)

    roster.fling(Direction.DOWN)
    device.waitForIdle(IDLE_TIMEOUT_MS)

    val refreshedRoster = device.wait(Until.findObject(By.res("roster")), UI_TIMEOUT_MS)
        ?: error("roster not found after downward fling")
    refreshedRoster.setGestureMargin(device.displayWidth / 5)
    refreshedRoster.fling(Direction.UP)
    device.waitForIdle(IDLE_TIMEOUT_MS)
}

internal fun MacrobenchmarkScope.playRandomTrackJourney() {
    check(device.wait(Until.hasObject(By.res("track_item")), UI_TIMEOUT_MS)) {
        "No track_item found in roster"
    }
    runCatching {
        val trackItems = device.findObjects(By.res("track_item"))
        check(trackItems.isNotEmpty()) { "No track_item found in roster" }
        val index = (iteration ?: 0) % trackItems.size
        trackItems[index].click()
    }.getOrElse {
        // Retry once if LazyColumn auto-scroll invalidated the UiObject2 mid-lookup.
        device.waitForIdle(IDLE_TIMEOUT_MS)
        val trackItems = device.findObjects(By.res("track_item"))
        check(trackItems.isNotEmpty()) { "No track_item found in roster on retry" }
        val index = (iteration ?: 0) % trackItems.size
        trackItems[index].click()
    }

    check(device.wait(Until.hasObject(By.res("miniplayer")), UI_TIMEOUT_MS)) {
        "miniplayer did not appear after selecting a track"
    }
    device.waitForIdle(IDLE_TIMEOUT_MS)
    Thread.sleep(AUDIO_SETTLE_MS)
}

internal fun MacrobenchmarkScope.interactWithMiniplayerJourney() {
    check(device.wait(Until.hasObject(By.res("miniplayer_content")), UI_TIMEOUT_MS)) {
        "miniplayer_content not found"
    }

    device.wait(Until.findObject(By.res("miniplayer_playpause")), UI_TIMEOUT_MS)?.click()
        ?: error("miniplayer_playpause not found")
    device.waitForIdle(IDLE_TIMEOUT_MS)
    Thread.sleep(500L)

    device.wait(Until.findObject(By.res("miniplayer_playpause")), UI_TIMEOUT_MS)?.click()
        ?: error("miniplayer_playpause not found")
    device.waitForIdle(IDLE_TIMEOUT_MS)
    Thread.sleep(500L)

    device.wait(Until.findObject(By.res("miniplayer_next")), UI_TIMEOUT_MS)?.click()
        ?: error("miniplayer_next not found")
    device.waitForIdle(IDLE_TIMEOUT_MS)
    Thread.sleep(AUDIO_SETTLE_MS)
}

internal fun MacrobenchmarkScope.miniToFullPlayerJourney() {
    val miniplayerContent = device.wait(Until.findObject(By.res("miniplayer_content")), UI_TIMEOUT_MS)
        ?: error("miniplayer_content not found")

    val center = miniplayerContent.visibleCenter
    // Swipe across the full display height so BottomSheetScaffold crosses its expansion
    // threshold on both compact phones (Pixel 10a) and large screens (Pixel Tablet).
    device.swipe(
        center.x,
        center.y,
        center.x,
        device.displayHeight / 6,
        20,
    )

    if (!device.wait(Until.hasObject(By.res("full_player_playpause")), UI_TIMEOUT_MS)) {
        device.findObject(By.res("miniplayer_content"))?.click()
    }

    check(device.wait(Until.hasObject(By.res("full_player_playpause")), UI_TIMEOUT_MS)) {
        "full_player_playpause not visible after expanding miniplayer"
    }
    device.waitForIdle(IDLE_TIMEOUT_MS)
}

internal fun MacrobenchmarkScope.interactWithFullPlayerJourney() {
    check(device.wait(Until.hasObject(By.res("full_player_playpause")), UI_TIMEOUT_MS)) {
        "full_player_playpause not found"
    }
    device.waitForIdle(IDLE_TIMEOUT_MS)

    device.findObject(By.res("full_player_seekbar"))?.click()
    device.waitForIdle(IDLE_TIMEOUT_MS)

    device.findObject(By.res("full_player_repeat"))?.click()
    device.waitForIdle(IDLE_TIMEOUT_MS)
    device.findObject(By.res("full_player_repeat"))?.click()
    device.waitForIdle(IDLE_TIMEOUT_MS)

    device.wait(Until.findObject(By.res("full_player_playpause")), UI_TIMEOUT_MS)?.click()
        ?: error("full_player_playpause not found")
    device.waitForIdle(IDLE_TIMEOUT_MS)
    Thread.sleep(500L)

    device.wait(Until.findObject(By.res("full_player_playpause")), UI_TIMEOUT_MS)?.click()
        ?: error("full_player_playpause not found")
    device.waitForIdle(IDLE_TIMEOUT_MS)
    Thread.sleep(500L)
}

internal fun MacrobenchmarkScope.collapseFullPlayerJourney() {
    val collapseButton = device.wait(Until.findObject(By.res("full_player_collapse")), UI_TIMEOUT_MS)
        ?: error("full_player_collapse not found")

    collapseButton.click()
    check(device.wait(Until.gone(By.res("full_player")), UI_TIMEOUT_MS)) {
        "full_player did not collapse"
    }
    check(device.wait(Until.hasObject(By.res("miniplayer")), UI_TIMEOUT_MS)) {
        "miniplayer not visible after collapsing full_player"
    }
    device.waitForIdle(IDLE_TIMEOUT_MS)
}
