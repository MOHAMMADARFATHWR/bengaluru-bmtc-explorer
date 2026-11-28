package com.example.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.domain.model.GtfsSyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class GtfsMetadata(
    val isReady: Boolean = false,
    val lastSyncedEpochMs: Long = 0L,
    val routeCount: Int = 0,
    val stopCount: Int = 0,
    val tripCount: Int = 0
)

/**
 * DataStore-backed persistence for both GTFS completion metadata and real-time
 * WorkManager download/parsing progress observed by the first-launch UI.
 */
@Singleton
class GtfsPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val IS_READY = booleanPreferencesKey("gtfs_ready")
        val LAST_SYNC_MS = longPreferencesKey("gtfs_last_sync_ms")
        val ROUTE_COUNT = intPreferencesKey("gtfs_route_count")
        val STOP_COUNT = intPreferencesKey("gtfs_stop_count")
        val TRIP_COUNT = intPreferencesKey("gtfs_trip_count")

        // Live progress tracking keys updated by GtfsImportWorker
        val SYNC_PHASE = stringPreferencesKey("gtfs_sync_phase")
        val SYNC_STAGE = stringPreferencesKey("gtfs_sync_stage")
        val SYNC_PROGRESS = floatPreferencesKey("gtfs_sync_progress")
        val SYNC_DETAIL = stringPreferencesKey("gtfs_sync_detail")
        val SYNC_ERROR = stringPreferencesKey("gtfs_sync_error")
    }

    val metadataFlow: Flow<GtfsMetadata> = dataStore.data.map { prefs ->
        GtfsMetadata(
            isReady = prefs[Keys.IS_READY] ?: false,
            lastSyncedEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L,
            routeCount = prefs[Keys.ROUTE_COUNT] ?: 0,
            stopCount = prefs[Keys.STOP_COUNT] ?: 0,
            tripCount = prefs[Keys.TRIP_COUNT] ?: 0
        )
    }

    val syncStateFlow: Flow<GtfsSyncState> = dataStore.data.map { prefs ->
        when (prefs[Keys.SYNC_PHASE]) {
            PHASE_DOWNLOADING -> GtfsSyncState.Downloading(
                progress = prefs[Keys.SYNC_PROGRESS] ?: 0f,
                message = prefs[Keys.SYNC_DETAIL] ?: "Downloading Bengaluru GTFS…"
            )
            PHASE_PARSING -> GtfsSyncState.Parsing(
                stage = prefs[Keys.SYNC_STAGE] ?: "Parsing",
                progress = prefs[Keys.SYNC_PROGRESS] ?: 0f,
                detail = prefs[Keys.SYNC_DETAIL] ?: "Parsing bus schedules…"
            )
            PHASE_READY -> GtfsSyncState.Ready(
                routeCount = prefs[Keys.ROUTE_COUNT] ?: 0,
                stopCount = prefs[Keys.STOP_COUNT] ?: 0,
                tripCount = prefs[Keys.TRIP_COUNT] ?: 0,
                lastUpdatedEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L
            )
            PHASE_ERROR -> GtfsSyncState.Error(
                message = prefs[Keys.SYNC_ERROR] ?: "Failed to sync Bengaluru GTFS."
            )
            else -> {
                if (prefs[Keys.IS_READY] == true) {
                    GtfsSyncState.Ready(
                        routeCount = prefs[Keys.ROUTE_COUNT] ?: 0,
                        stopCount = prefs[Keys.STOP_COUNT] ?: 0,
                        tripCount = prefs[Keys.TRIP_COUNT] ?: 0,
                        lastUpdatedEpochMs = prefs[Keys.LAST_SYNC_MS] ?: 0L
                    )
                } else {
                    GtfsSyncState.Checking
                }
            }
        }
    }

    suspend fun getMetadata(): GtfsMetadata = metadataFlow.first()

    suspend fun updateProgress(state: GtfsSyncState) {
        dataStore.edit { prefs ->
            when (state) {
                is GtfsSyncState.Checking -> {
                    prefs[Keys.SYNC_PHASE] = PHASE_CHECKING
                    prefs[Keys.SYNC_PROGRESS] = 0f
                    prefs[Keys.SYNC_DETAIL] = "Checking offline GTFS cache…"
                    prefs.remove(Keys.SYNC_ERROR)
                }
                is GtfsSyncState.Downloading -> {
                    prefs[Keys.SYNC_PHASE] = PHASE_DOWNLOADING
                    prefs[Keys.SYNC_STAGE] = "Downloading"
                    prefs[Keys.SYNC_PROGRESS] = state.progress
                    prefs[Keys.SYNC_DETAIL] = state.message
                    prefs.remove(Keys.SYNC_ERROR)
                }
                is GtfsSyncState.Parsing -> {
                    prefs[Keys.SYNC_PHASE] = PHASE_PARSING
                    prefs[Keys.SYNC_STAGE] = state.stage
                    prefs[Keys.SYNC_PROGRESS] = state.progress
                    prefs[Keys.SYNC_DETAIL] = state.detail
                    prefs.remove(Keys.SYNC_ERROR)
                }
                is GtfsSyncState.Ready -> {
                    prefs[Keys.SYNC_PHASE] = PHASE_READY
                    prefs[Keys.IS_READY] = true
                    prefs[Keys.LAST_SYNC_MS] = state.lastUpdatedEpochMs
                    prefs[Keys.ROUTE_COUNT] = state.routeCount
                    prefs[Keys.STOP_COUNT] = state.stopCount
                    prefs[Keys.TRIP_COUNT] = state.tripCount
                    prefs[Keys.SYNC_PROGRESS] = 1f
                    prefs[Keys.SYNC_DETAIL] = "Ready"
                    prefs.remove(Keys.SYNC_ERROR)
                }
                is GtfsSyncState.Error -> {
                    prefs[Keys.SYNC_PHASE] = PHASE_ERROR
                    prefs[Keys.SYNC_ERROR] = state.message
                }
            }
        }
    }

    suspend fun saveSyncComplete(routeCount: Int, stopCount: Int, tripCount: Int) {
        updateProgress(
            GtfsSyncState.Ready(
                routeCount = routeCount,
                stopCount = stopCount,
                tripCount = tripCount,
                lastUpdatedEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearSync() {
        dataStore.edit { it.clear() }
    }

    companion object {
        private const val PHASE_CHECKING = "checking"
        private const val PHASE_DOWNLOADING = "downloading"
        private const val PHASE_PARSING = "parsing"
        private const val PHASE_READY = "ready"
        private const val PHASE_ERROR = "error"
    }
}
