package com.mateusrodcosta.apps.vidyamusic.domain.usecases

import com.mateusrodcosta.apps.vidyamusic.domain.entity.TrackEntity
import org.koin.core.annotation.Factory
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

@Factory
class SelectNextTrackUseCase {

    fun calculateMaxHistory(tracksCount: Int): Int {
        if (tracksCount <= 0) return 0
        return min(ceil(sqrt(tracksCount.toDouble())).toInt(), 50)
    }

    operator fun invoke(
        tracks: List<TrackEntity>,
        chosenIds: Set<String>,
        blockedIds: Set<String>,
        historyIds: List<String>,
        chosenOdds: Int = 0,
        random: Random = Random.Default
    ): Int {
        if (tracks.isEmpty()) return -1

        val availableIndices = tracks.indices.filter { i ->
            val trackId = tracks[i].id.toString()
            if (blockedIds.contains(trackId)) return@filter false
            if (chosenOdds == 0 && chosenIds.contains(trackId)) return@filter false
            true
        }

        if (availableIndices.isEmpty()) {
            val nonBlocked = tracks.indices.filter { i -> !blockedIds.contains(tracks[i].id.toString()) }
            return if (nonBlocked.isNotEmpty()) nonBlocked[random.nextInt(nonBlocked.size)] else 0
        }

        val maxHistory = calculateMaxHistory(tracks.size)
        val recentHistorySet = historyIds.takeLast(maxHistory).toSet()

        val isChosenRoll = chosenOdds > 0 && random.nextInt(100) < chosenOdds

        if (isChosenRoll && chosenIds.isNotEmpty()) {
            val chosenCandidateIndices = availableIndices.filter { i -> chosenIds.contains(tracks[i].id.toString()) }

            if (chosenCandidateIndices.isNotEmpty()) {
                val bucket0 = chosenCandidateIndices.filter { i -> !recentHistorySet.contains(tracks[i].id.toString()) }
                if (bucket0.isNotEmpty()) {
                    return bucket0[random.nextInt(bucket0.size)]
                }

                return chosenCandidateIndices[random.nextInt(chosenCandidateIndices.size)]
            }
        }

        val bucket2NonHistory = availableIndices.filter { i -> !recentHistorySet.contains(tracks[i].id.toString()) }
        if (bucket2NonHistory.isNotEmpty()) {
            return bucket2NonHistory[random.nextInt(bucket2NonHistory.size)]
        }

        return availableIndices[random.nextInt(availableIndices.size)]
    }
}
