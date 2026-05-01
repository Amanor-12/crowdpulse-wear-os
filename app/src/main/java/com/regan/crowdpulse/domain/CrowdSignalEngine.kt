package com.regan.crowdpulse.domain

import com.regan.crowdpulse.model.CrowdSnapshot
import com.regan.crowdpulse.model.CrowdStatus
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

object CrowdSignalEngine {
    fun generateSnapshot(
        now: ZonedDateTime,
        recentCheckIns: Int,
        totalCheckIns: Int,
    ): CrowdSnapshot {
        val nearbyDeviceSignal = nearbyDeviceSignal(now, recentCheckIns)
        val timePatternSignal = timePatternSignal(now)
        val userCheckInSignal = checkInSignal(recentCheckIns)
        val score = (
            nearbyDeviceSignal * 0.48f +
                timePatternSignal * 0.34f +
                userCheckInSignal * 0.18f
            ).roundToInt()
            .coerceIn(0, 100)
        val status = CrowdStatus.fromScore(score)

        return CrowdSnapshot(
            score = score,
            status = status,
            nearbyDeviceSignal = nearbyDeviceSignal,
            timePatternSignal = timePatternSignal,
            userCheckInSignal = userCheckInSignal,
            totalCheckIns = totalCheckIns,
            updatedAt = now.toInstant(),
            summary = buildSummary(status, nearbyDeviceSignal, timePatternSignal, recentCheckIns),
        )
    }

    internal fun nearbyDeviceSignal(
        now: ZonedDateTime,
        recentCheckIns: Int,
    ): Int {
        val quarterHourBucket = now.dayOfYear * 96 + now.hour * 4 + now.minute / 15
        val syntheticVariance = abs((quarterHourBucket * 37) xor (now.dayOfWeek.value * 19)) % 28
        val base = when (now.hour) {
            in 6..9 -> 70
            in 12..13 -> 62
            in 17..19 -> 82
            in 20..22 -> 58
            in 0..5 -> 14
            else -> 38
        }
        val weekendAdjustment = if (now.dayOfWeek.value >= 6) {
            when (now.hour) {
                in 10..14 -> 12
                in 20..23 -> 8
                else -> -5
            }
        } else {
            0
        }

        return (base + syntheticVariance - 13 + weekendAdjustment + recentCheckIns * 5)
            .coerceIn(0, 100)
    }

    internal fun timePatternSignal(now: ZonedDateTime): Int = when (now.hour) {
        in 0..5 -> 10
        in 6..8 -> 76
        in 9..11 -> 42
        in 12..13 -> 67
        in 14..16 -> 48
        in 17..19 -> 86
        in 20..22 -> 54
        else -> 26
    }.let { base ->
        if (now.dayOfWeek.value >= 6) {
            when (now.hour) {
                in 9..12 -> base + 6
                in 17..19 -> base - 12
                else -> base
            }
        } else {
            base
        }
    }.coerceIn(0, 100)

    internal fun checkInSignal(recentCheckIns: Int): Int = when {
        recentCheckIns <= 0 -> 0
        recentCheckIns == 1 -> 24
        recentCheckIns == 2 -> 40
        recentCheckIns == 3 -> 58
        recentCheckIns == 4 -> 72
        else -> 88
    }

    private fun buildSummary(
        status: CrowdStatus,
        nearbyDeviceSignal: Int,
        timePatternSignal: Int,
        recentCheckIns: Int,
    ): String {
        val dominantSignal = listOf(
            nearbyDeviceSignal to "nearby",
            timePatternSignal to "time",
            (recentCheckIns * 20).coerceAtMost(100) to "check-ins",
        ).maxByOrNull { it.first }?.second ?: "nearby"

        return when (status) {
            CrowdStatus.BUSY -> when (dominantSignal) {
                "nearby" -> "Simulated nearby device activity is spiking right now."
                "time" -> "Time-of-day patterns suggest a rush window around you."
                else -> "Recent user check-ins are pushing the density score upward."
            }

            CrowdStatus.STEADY -> when (dominantSignal) {
                "nearby" -> "There is a noticeable but manageable amount of ambient movement."
                "time" -> "The current time window hints at normal foot traffic."
                else -> "Check-ins suggest moderate activity building nearby."
            }

            CrowdStatus.QUIET -> if (recentCheckIns == 0) {
                "Signals are calm across the board, so the area looks open."
            } else {
                "A few people checked in, but the space still feels relatively quiet."
            }
        }
    }
}
