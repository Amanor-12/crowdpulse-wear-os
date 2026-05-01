package com.regan.crowdpulse.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.regan.crowdpulse.data.CrowdRepository
import com.regan.crowdpulse.model.CrowdHistoryPoint
import com.regan.crowdpulse.model.CrowdSnapshot
import com.regan.crowdpulse.notifications.CrowdNotificationManager
import com.regan.crowdpulse.workers.CrowdPulseScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CrowdPulseUiState(
    val snapshot: CrowdSnapshot = CrowdSnapshot.placeholder(),
    val history: List<CrowdHistoryPoint> = emptyList(),
    val alertsEnabled: Boolean = true,
    val totalCheckIns: Int = 0,
    val isRefreshing: Boolean = false,
)

class CrowdPulseViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CrowdRepository(application.applicationContext)
    private val isRefreshing = MutableStateFlow(false)

    val uiState =
        combine(repository.appState, isRefreshing) { state, refreshing ->
            CrowdPulseUiState(
                snapshot = state.snapshot,
                history = state.history,
                alertsEnabled = state.alertsEnabled,
                totalCheckIns = state.totalCheckIns,
                isRefreshing = refreshing,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = CrowdPulseUiState(),
        )

    init {
        viewModelScope.launch {
            CrowdPulseScheduler.ensureScheduled(getApplication())
            repository.ensureSeededSnapshot()
            CrowdPulseScheduler.requestTileRefresh(getApplication())
        }
    }

    fun refresh() {
        launchTrackedTask {
            refreshAndMaybeNotify { repository.refreshSnapshot() }
            CrowdPulseScheduler.requestTileRefresh(getApplication())
        }
    }

    fun checkIn() {
        launchTrackedTask {
            refreshAndMaybeNotify { repository.recordCheckIn() }
            CrowdPulseScheduler.requestTileRefresh(getApplication())
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAlertsEnabled(enabled)
        }
    }

    private fun launchTrackedTask(block: suspend () -> Unit) {
        if (isRefreshing.value) return
        viewModelScope.launch {
            isRefreshing.value = true
            try {
                block()
            } finally {
                isRefreshing.value = false
            }
        }
    }

    private suspend fun refreshAndMaybeNotify(refreshAction: suspend () -> CrowdSnapshot) {
        val stateBefore = repository.appState.first()
        val currentSnapshot = refreshAction()
        val notificationManager = CrowdNotificationManager(getApplication())
        val newAlertStatus = notificationManager.maybeNotifyStatusChange(
            previous = stateBefore.snapshot,
            current = currentSnapshot,
            lastAlertedStatus = stateBefore.lastAlertedStatus,
            alertsEnabled = stateBefore.alertsEnabled,
        )
        repository.setLastAlertedStatus(newAlertStatus)
    }
}
