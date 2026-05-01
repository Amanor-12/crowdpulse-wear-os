package com.regan.crowdpulse.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.regan.crowdpulse.data.CrowdRepository
import com.regan.crowdpulse.notifications.CrowdNotificationManager
import kotlinx.coroutines.flow.first

class CrowdPulseWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result = runCatching {
        val repository = CrowdRepository(applicationContext)
        val stateBefore = repository.appState.first()
        val currentSnapshot = repository.refreshSnapshot()
        val notificationManager = CrowdNotificationManager(applicationContext)
        val newAlertStatus = notificationManager.maybeNotifyStatusChange(
            previous = stateBefore.snapshot,
            current = currentSnapshot,
            lastAlertedStatus = stateBefore.lastAlertedStatus,
            alertsEnabled = stateBefore.alertsEnabled,
        )
        repository.setLastAlertedStatus(newAlertStatus)
        CrowdPulseScheduler.requestTileRefresh(applicationContext)
    }.fold(
        onSuccess = { Result.success() },
        onFailure = { Result.retry() },
    )
}
