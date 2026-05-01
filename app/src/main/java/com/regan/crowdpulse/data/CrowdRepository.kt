package com.regan.crowdpulse.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.regan.crowdpulse.domain.CrowdSignalEngine
import com.regan.crowdpulse.model.CrowdAppState
import com.regan.crowdpulse.model.CrowdHistoryPoint
import com.regan.crowdpulse.model.CrowdSnapshot
import com.regan.crowdpulse.model.CrowdStatus
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val DATASTORE_NAME = "crowd_pulse_preferences"
private val Context.crowdPulseStore by preferencesDataStore(name = DATASTORE_NAME)

class CrowdRepository(private val context: Context) {
    val appState: Flow<CrowdAppState> =
        context.crowdPulseStore.data
            .catch { error ->
                if (error is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw error
                }
            }
            .map(::mapPreferences)

    suspend fun ensureSeededSnapshot() {
        val state = appState.first()
        if (state.snapshot.updatedAt == Instant.EPOCH) {
            refreshSnapshot()
        }
    }

    suspend fun refreshSnapshot(now: ZonedDateTime = ZonedDateTime.now()): CrowdSnapshot {
        val state = appState.first()
        val cleanedCheckIns = sanitizeRecentCheckIns(state.recentCheckInEpochs, now.toInstant())
        val snapshot = CrowdSignalEngine.generateSnapshot(
            now = now,
            recentCheckIns = cleanedCheckIns.size,
            totalCheckIns = state.totalCheckIns,
        )
        persistSnapshot(
            snapshot = snapshot,
            alertsEnabled = state.alertsEnabled,
            totalCheckIns = state.totalCheckIns,
            recentCheckIns = cleanedCheckIns,
            history = state.history,
            lastAlertedStatus = state.lastAlertedStatus,
        )
        return snapshot
    }

    suspend fun recordCheckIn(now: ZonedDateTime = ZonedDateTime.now()): CrowdSnapshot {
        val state = appState.first()
        val newCheckIns = sanitizeRecentCheckIns(
            timestamps = state.recentCheckInEpochs + now.toInstant().toEpochMilli(),
            reference = now.toInstant(),
        )
        val nextTotal = state.totalCheckIns + 1
        val snapshot = CrowdSignalEngine.generateSnapshot(
            now = now,
            recentCheckIns = newCheckIns.size,
            totalCheckIns = nextTotal,
        )
        persistSnapshot(
            snapshot = snapshot,
            alertsEnabled = state.alertsEnabled,
            totalCheckIns = nextTotal,
            recentCheckIns = newCheckIns,
            history = state.history,
            lastAlertedStatus = state.lastAlertedStatus,
        )
        return snapshot
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.crowdPulseStore.edit { preferences ->
            preferences[Keys.alertsEnabled] = enabled
            if (!enabled) {
                preferences.remove(Keys.lastAlertedStatus)
            }
        }
    }

    suspend fun setLastAlertedStatus(status: CrowdStatus?) {
        context.crowdPulseStore.edit { preferences ->
            if (status == null) {
                preferences.remove(Keys.lastAlertedStatus)
            } else {
                preferences[Keys.lastAlertedStatus] = status.name
            }
        }
    }

    private suspend fun persistSnapshot(
        snapshot: CrowdSnapshot,
        alertsEnabled: Boolean,
        totalCheckIns: Int,
        recentCheckIns: List<Long>,
        history: List<CrowdHistoryPoint>,
        lastAlertedStatus: CrowdStatus?,
    ) {
        val newHistory = (listOf(snapshot.toHistoryPoint()) + history)
            .sortedByDescending { it.timestamp }
            .take(HISTORY_LIMIT)

        context.crowdPulseStore.edit { preferences ->
            preferences[Keys.score] = snapshot.score
            preferences[Keys.status] = snapshot.status.name
            preferences[Keys.nearbySignal] = snapshot.nearbyDeviceSignal
            preferences[Keys.timeSignal] = snapshot.timePatternSignal
            preferences[Keys.checkInSignal] = snapshot.userCheckInSignal
            preferences[Keys.totalCheckIns] = totalCheckIns
            preferences[Keys.updatedAt] = snapshot.updatedAt.toEpochMilli()
            preferences[Keys.summary] = snapshot.summary
            preferences[Keys.alertsEnabled] = alertsEnabled
            preferences[Keys.recentCheckIns] = recentCheckIns.map(Long::toString).toSet()
            preferences[Keys.history] = newHistory.map(::encodeHistoryPoint).toSet()

            if (lastAlertedStatus == null) {
                preferences.remove(Keys.lastAlertedStatus)
            } else {
                preferences[Keys.lastAlertedStatus] = lastAlertedStatus.name
            }
        }
    }

    private fun mapPreferences(preferences: Preferences): CrowdAppState {
        val history = preferences[Keys.history]
            .orEmpty()
            .mapNotNull(::decodeHistoryPoint)
            .sortedByDescending { it.timestamp }
            .take(HISTORY_LIMIT)

        val snapshot = CrowdSnapshot(
            score = preferences[Keys.score] ?: CrowdSnapshot.placeholder().score,
            status = CrowdStatus.fromName(preferences[Keys.status]),
            nearbyDeviceSignal = preferences[Keys.nearbySignal] ?: CrowdSnapshot.placeholder().nearbyDeviceSignal,
            timePatternSignal = preferences[Keys.timeSignal] ?: CrowdSnapshot.placeholder().timePatternSignal,
            userCheckInSignal = preferences[Keys.checkInSignal] ?: CrowdSnapshot.placeholder().userCheckInSignal,
            totalCheckIns = preferences[Keys.totalCheckIns] ?: 0,
            updatedAt = Instant.ofEpochMilli(preferences[Keys.updatedAt] ?: 0L),
            summary = preferences[Keys.summary] ?: CrowdSnapshot.placeholder().summary,
        )

        return CrowdAppState(
            snapshot = snapshot,
            history = history,
            alertsEnabled = preferences[Keys.alertsEnabled] ?: true,
            totalCheckIns = preferences[Keys.totalCheckIns] ?: 0,
            recentCheckInEpochs = preferences[Keys.recentCheckIns]
                .orEmpty()
                .mapNotNull { it.toLongOrNull() }
                .sortedDescending(),
            lastAlertedStatus = preferences[Keys.lastAlertedStatus]?.let(CrowdStatus::fromName),
        )
    }

    private fun sanitizeRecentCheckIns(
        timestamps: List<Long>,
        reference: Instant,
    ): List<Long> =
        timestamps
            .distinct()
            .filter { epochMillis ->
                val age = Duration.between(Instant.ofEpochMilli(epochMillis), reference)
                !age.isNegative && age <= RECENT_CHECK_IN_WINDOW
            }
            .sortedDescending()

    private fun CrowdSnapshot.toHistoryPoint(): CrowdHistoryPoint =
        CrowdHistoryPoint(
            score = score,
            status = status,
            timestamp = updatedAt,
        )

    private fun encodeHistoryPoint(point: CrowdHistoryPoint): String =
        "${point.timestamp.toEpochMilli()},${point.score},${point.status.name}"

    private fun decodeHistoryPoint(encoded: String): CrowdHistoryPoint? {
        val parts = encoded.split(",")
        if (parts.size != 3) return null

        val timestamp = parts[0].toLongOrNull()?.let(Instant::ofEpochMilli) ?: return null
        val score = parts[1].toIntOrNull() ?: return null
        val status = CrowdStatus.fromName(parts[2])

        return CrowdHistoryPoint(
            score = score,
            status = status,
            timestamp = timestamp,
        )
    }

    companion object {
        private val RECENT_CHECK_IN_WINDOW: Duration = Duration.ofHours(4)
        private const val HISTORY_LIMIT = 12
    }

    private object Keys {
        val alertsEnabled = booleanPreferencesKey("alerts_enabled")
        val score = intPreferencesKey("last_score")
        val status = stringPreferencesKey("last_status")
        val nearbySignal = intPreferencesKey("nearby_signal")
        val timeSignal = intPreferencesKey("time_signal")
        val checkInSignal = intPreferencesKey("check_in_signal")
        val totalCheckIns = intPreferencesKey("total_check_ins")
        val updatedAt = longPreferencesKey("updated_at_epoch_millis")
        val summary = stringPreferencesKey("summary")
        val recentCheckIns = stringSetPreferencesKey("recent_check_ins")
        val history = stringSetPreferencesKey("history")
        val lastAlertedStatus = stringPreferencesKey("last_alerted_status")
    }
}
