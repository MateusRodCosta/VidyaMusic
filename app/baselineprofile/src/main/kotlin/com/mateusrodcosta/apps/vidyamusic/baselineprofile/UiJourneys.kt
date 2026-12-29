package com.mateusrodcosta.apps.vidyamusic.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

private const val NETWORK_CONTENT_TIMEOUT_MS = 15_000L
private const val UI_TIMEOUT_MS = 5_000L
private const val AUDIO_SETTLE_MS = 2_000L

internal fun MacrobenchmarkScope.grantNotificationPermission(packageName: String) {
    device.executeShellCommand("pm grant $packageName android.permission.POST_NOTIFICATIONS")
}

internal fun MacrobenchmarkScope.waitForAsyncContent() {
    val roster = device.wait(Until.findObject(By.res("roster")), NETWORK_CONTENT_TIMEOUT_MS)
        ?: error("roster not found within ${NETWORK_CONTENT_TIMEOUT_MS}ms")
    check(roster.wait(Until.hasObject(By.res("track_item")), NETWORK_CONTENT_TIMEOUT_MS)) {
        "track_item not loaded within ${NETWORK_CONTENT_TIMEOUT_MS}ms"
    }
    device.waitForIdle()
}

internal fun MacrobenchmarkScope.scrollRosterJourney() {
    val roster = device.wait(Until.findObject(By.res("roster")), UI_TIMEOUT_MS)
        ?: error("roster not found")
    roster.setGestureMargin(device.displayWidth / 5)

    roster.fling(Direction.DOWN)
    device.waitForIdle()

    roster.fling(Direction.UP)
    device.waitForIdle()
}

internal fun MacrobenchmarkScope.playRandomTrackJourney() {
    val roster = device.wait(Until.findObject(By.res("roster")), UI_TIMEOUT_MS)
        ?: error("roster not found")
    val trackItems = roster.findObjects(By.res("track_item"))
    check(trackItems.isNotEmpty()) { "No track_item found in roster" }

    val index = (iteration ?: 0) % trackItems.size
    trackItems[index].click()
    device.wait(Until.hasObject(By.res("miniplayer")), UI_TIMEOUT_MS)
    device.waitForIdle()
    Thread.sleep(AUDIO_SETTLE_MS)
}

internal fun MacrobenchmarkScope.interactWithMiniplayerJourney() {
    val miniplayer = device.wait(Until.findObject(By.res("miniplayer")), UI_TIMEOUT_MS)
        ?: error("miniplayer not found")
    val miniplayerContent = miniplayer.wait(Until.findObject(By.res("miniplayer_content")), UI_TIMEOUT_MS)
        ?: error("miniplayer_content not found")

    val playPauseButton = miniplayerContent.findObject(By.res("miniplayer_playpause"))
        ?: error("miniplayer_playpause not found")
    val nextButton = miniplayerContent.findObject(By.res("miniplayer_next"))
        ?: error("miniplayer_next not found")

    playPauseButton.click()
    device.waitForIdle()
    Thread.sleep(1_000L)

    playPauseButton.click()
    device.waitForIdle()
    Thread.sleep(1_000L)

    nextButton.click()
    device.waitForIdle()
    Thread.sleep(AUDIO_SETTLE_MS)
}

internal fun MacrobenchmarkScope.miniToFullPlayerJourney() {
    val miniplayerContent = device.wait(Until.findObject(By.res("miniplayer_content")), UI_TIMEOUT_MS)
        ?: error("miniplayer_content not found")

    miniplayerContent.swipe(Direction.UP, 1.0f)
    device.wait(Until.gone(By.res("miniplayer")), UI_TIMEOUT_MS)
    device.wait(Until.hasObject(By.res("full_player_playpause")), UI_TIMEOUT_MS)
    device.waitForIdle()
}

internal fun MacrobenchmarkScope.interactWithFullPlayerJourney() {
    val playPauseButton = device.wait(Until.findObject(By.res("full_player_playpause")), UI_TIMEOUT_MS)
        ?: error("full_player_playpause not found")
    device.waitForIdle()

    device.findObject(By.res("full_player_seekbar"))?.click()
    device.waitForIdle()

    playPauseButton.click()
    device.waitForIdle()
    Thread.sleep(1_000L)

    playPauseButton.click()
    device.waitForIdle()
    Thread.sleep(1_000L)
}

internal fun MacrobenchmarkScope.collapseFullPlayerJourney() {
    val collapseButton = device.wait(Until.findObject(By.res("full_player_collapse")), UI_TIMEOUT_MS)
        ?: error("full_player_collapse not found")

    collapseButton.click()
    device.wait(Until.gone(By.res("full_player")), UI_TIMEOUT_MS)
    device.wait(Until.hasObject(By.res("miniplayer")), UI_TIMEOUT_MS)
    device.waitForIdle()
}
