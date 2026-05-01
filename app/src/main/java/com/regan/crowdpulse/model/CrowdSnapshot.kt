package com.regan.crowdpulse.model

import java.time.Instant

enum class CrowdStatus(
    val label: String,
    val detail: String,
    val shortLabel: String,
) {
    QUIET(
        label = "Quiet",
        detail = "Low ambient activity. Good time to move or stay put.",
        shortLabel = "Calm",
    ),
    STEADY(
        label = "Steady",
        detail = "Moderate flow around you. Expect normal movement.",
        shortLabel = "Normal",
    ),
    BUSY(
        label = "Busy",
        detail = "Crowd activity is elevated. Expect slower movement.",
        shortLabel = "Peak",
    ),
    ;

    companion object {
        fun fromScore(score: Int): CrowdStatus = when {
            score >= 68 -> BUSY
            score >= 35 -> STEADY
            else -> QUIET
        }

        fun fromName(name: String?): CrowdStatus =
            entries.firstOrNull { it.name == name } ?: QUIET
    }
}

data class CrowdSnapshot(
    val score: Int,
    val status: CrowdStatus,
    val nearbyDeviceSignal: Int,
    val timePatternSignal: Int,
    val userCheckInSignal: Int,
    val totalCheckIns: Int,
    val updatedAt: Instant,
    val summary: String,
) {
    val progress: Float
        get() = score / 100f

    companion object {
        fun placeholder(): CrowdSnapshot =
            CrowdSnapshot(
                score = 24,
                status = CrowdStatus.QUIET,
                nearbyDeviceSignal = 18,
                timePatternSignal = 22,
                userCheckInSignal = 0,
                totalCheckIns = 0,
                updatedAt = Instant.EPOCH,
                summary = "Refresh once to estimate how busy your current area feels.",
            )
    }
}

data class CrowdHistoryPoint(
    val score: Int,
    val status: CrowdStatus,
    val timestamp: Instant,
)

data class CrowdAppState(
    val snapshot: CrowdSnapshot = CrowdSnapshot.placeholder(),
    val history: List<CrowdHistoryPoint> = emptyList(),
    val alertsEnabled: Boolean = true,
    val totalCheckIns: Int = 0,
    val recentCheckInEpochs: List<Long> = emptyList(),
    val lastAlertedStatus: CrowdStatus? = null,
)
