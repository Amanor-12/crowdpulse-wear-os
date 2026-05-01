package com.regan.crowdpulse.tile

import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.modifiers.LayoutModifier
import androidx.wear.protolayout.modifiers.contentDescription
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import com.regan.crowdpulse.data.CrowdRepository
import com.regan.crowdpulse.util.formatWatchTimestamp
import com.regan.crowdpulse.workers.CrowdPulseScheduler
import kotlinx.coroutines.flow.first

class CrowdPulseTileService : Material3TileService() {
    override suspend fun MaterialScope.tileResponse(
        requestParams: RequestBuilders.TileRequest,
    ): TileBuilders.Tile {
        val snapshot = CrowdRepository(applicationContext).appState.first().snapshot

        return TileBuilders.Tile.Builder()
            .setFreshnessIntervalMillis(CrowdPulseScheduler.UPDATE_INTERVAL_MINUTES * 60_000)
            .setTileTimeline(
                TimelineBuilders.Timeline.fromLayoutElement(
                    primaryLayout(
                        titleSlot = {
                            text("CrowdPulse".layoutString)
                        },
                        mainSlot = {
                            text(
                                text = "${snapshot.score} ${snapshot.status.shortLabel}".layoutString,
                                modifier = LayoutModifier.contentDescription(
                                    "Crowd density ${snapshot.score} ${snapshot.status.label}",
                                ),
                                maxLines = 2,
                            )
                        },
                        bottomSlot = {
                            text(snapshot.summary.take(30).layoutString, maxLines = 2)
                        },
                        labelForBottomSlot = {
                            text("Updated ${formatWatchTimestamp(snapshot.updatedAt)}".layoutString)
                        },
                    ),
                ),
            )
            .build()
    }
}
