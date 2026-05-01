package com.regan.crowdpulse.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

private val shortTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("h:mm")

fun formatWatchTimestamp(
    instant: Instant,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    if (instant == Instant.EPOCH) return "Pending"
    return timeFormatter.format(instant.atZone(zoneId))
}

fun formatSparklineLabel(
    instant: Instant,
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    if (instant == Instant.EPOCH) return "--"
    return shortTimeFormatter.format(instant.atZone(zoneId))
}
