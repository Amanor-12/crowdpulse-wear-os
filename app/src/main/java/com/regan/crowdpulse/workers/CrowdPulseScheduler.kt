package com.regan.crowdpulse.workers

import android.content.Context
import androidx.wear.tiles.TileService
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.regan.crowdpulse.tile.CrowdPulseTileService
import java.util.concurrent.TimeUnit

object CrowdPulseScheduler {
    const val UPDATE_INTERVAL_MINUTES = 15L
    private const val UNIQUE_WORK_NAME = "crowd_pulse_density_refresh"

    fun ensureScheduled(context: Context) {
        val request = PeriodicWorkRequestBuilder<CrowdPulseWorker>(
            UPDATE_INTERVAL_MINUTES,
            TimeUnit.MINUTES,
        )
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(false)
                    .build(),
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun requestTileRefresh(context: Context) {
        TileService.getUpdater(context).requestUpdate(CrowdPulseTileService::class.java)
    }
}
