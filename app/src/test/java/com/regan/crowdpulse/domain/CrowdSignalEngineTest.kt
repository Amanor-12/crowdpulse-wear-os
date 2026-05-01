package com.regan.crowdpulse.domain

import com.regan.crowdpulse.model.CrowdStatus
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrowdSignalEngineTest {
    private val zone: ZoneId = ZoneId.of("America/Toronto")

    @Test
    fun morningRushScoresHigherThanLateNight() {
        val morning = CrowdSignalEngine.generateSnapshot(
            now = ZonedDateTime.of(2026, 4, 20, 8, 15, 0, 0, zone),
            recentCheckIns = 1,
            totalCheckIns = 4,
        )
        val lateNight = CrowdSignalEngine.generateSnapshot(
            now = ZonedDateTime.of(2026, 4, 20, 2, 15, 0, 0, zone),
            recentCheckIns = 0,
            totalCheckIns = 4,
        )

        assertTrue(morning.score > lateNight.score)
    }

    @Test
    fun additionalCheckInsIncreaseCheckInSignal() {
        val oneCheckIn = CrowdSignalEngine.generateSnapshot(
            now = ZonedDateTime.of(2026, 4, 20, 12, 0, 0, 0, zone),
            recentCheckIns = 1,
            totalCheckIns = 1,
        )
        val fourCheckIns = CrowdSignalEngine.generateSnapshot(
            now = ZonedDateTime.of(2026, 4, 20, 12, 0, 0, 0, zone),
            recentCheckIns = 4,
            totalCheckIns = 4,
        )

        assertTrue(fourCheckIns.userCheckInSignal > oneCheckIn.userCheckInSignal)
        assertTrue(fourCheckIns.score > oneCheckIn.score)
    }

    @Test
    fun scoreThresholdsMapToExpectedStatuses() {
        assertEquals(CrowdStatus.QUIET, CrowdStatus.fromScore(20))
        assertEquals(CrowdStatus.STEADY, CrowdStatus.fromScore(52))
        assertEquals(CrowdStatus.BUSY, CrowdStatus.fromScore(89))
    }
}
