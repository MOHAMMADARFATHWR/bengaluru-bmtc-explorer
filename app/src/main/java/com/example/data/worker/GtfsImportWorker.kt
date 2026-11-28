package com.example.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.gtfs.GtfsSyncManager
import com.example.data.local.GtfsPreferences
import com.example.domain.model.GtfsSyncState
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * WorkManager-backed CoroutineWorker that downloads the Bengaluru GTFS zip archive,
 * extracts its CSV files, streams them via [com.example.data.gtfs.StreamingCsvReader]
 * into the Room database, and publishes progress updates via DataStore ([GtfsPreferences])
 * and WorkManager [setProgress].
 */
@HiltWorker
class GtfsImportWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val gtfsSyncManager: GtfsSyncManager,
    private val gtfsPreferences: GtfsPreferences
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val finalState = gtfsSyncManager.performDownloadExtractAndParse { state ->
                // Persist progress reactively in DataStore for UI observation
                gtfsPreferences.updateProgress(state)

                // Mirror progress into WorkManager WorkInfo.progress
                when (state) {
                    is GtfsSyncState.Checking -> setProgress(
                        workDataOf(
                            KEY_PHASE to PHASE_CHECKING,
                            KEY_STAGE to "Checking",
                            KEY_PROGRESS to 0f,
                            KEY_DETAIL to "Checking offline GTFS cache…"
                        )
                    )
                    is GtfsSyncState.Downloading -> setProgress(
                        workDataOf(
                            KEY_PHASE to PHASE_DOWNLOADING,
                            KEY_STAGE to "Downloading",
                            KEY_PROGRESS to state.progress,
                            KEY_DETAIL to state.message
                        )
                    )
                    is GtfsSyncState.Parsing -> setProgress(
                        workDataOf(
                            KEY_PHASE to PHASE_PARSING,
                            KEY_STAGE to state.stage,
                            KEY_PROGRESS to state.progress,
                            KEY_DETAIL to state.detail
                        )
                    )
                    is GtfsSyncState.Ready -> setProgress(
                        workDataOf(
                            KEY_PHASE to PHASE_READY,
                            KEY_STAGE to "Ready",
                            KEY_PROGRESS to 1f,
                            KEY_DETAIL to "Loaded ${state.routeCount} routes & ${state.stopCount} stops"
                        )
                    )
                    is GtfsSyncState.Error -> setProgress(
                        workDataOf(
                            KEY_PHASE to PHASE_ERROR,
                            KEY_STAGE to "Error",
                            KEY_PROGRESS to 0f,
                            KEY_DETAIL to state.message
                        )
                    )
                }
            }

            when (finalState) {
                is GtfsSyncState.Ready -> Result.success(
                    workDataOf(
                        KEY_ROUTE_COUNT to finalState.routeCount,
                        KEY_STOP_COUNT to finalState.stopCount,
                        KEY_TRIP_COUNT to finalState.tripCount
                    )
                )
                is GtfsSyncState.Error -> {
                    if (runAttemptCount < MAX_RETRIES) {
                        Result.retry()
                    } else {
                        Result.failure(workDataOf(KEY_ERROR_MESSAGE to finalState.message))
                    }
                }
                else -> Result.success()
            }
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "GTFS import failed"
            gtfsPreferences.updateProgress(GtfsSyncState.Error(msg))
            if (runAttemptCount < MAX_RETRIES) {
                Result.retry()
            } else {
                Result.failure(workDataOf(KEY_ERROR_MESSAGE to msg))
            }
        }
    }

    companion object {
        const val UNIQUE_IMPORT_WORK_NAME = "bmtc_gtfs_initial_import"
        private const val MAX_RETRIES = 2

        const val KEY_PHASE = "gtfs_phase"
        const val KEY_STAGE = "gtfs_stage"
        const val KEY_PROGRESS = "gtfs_progress"
        const val KEY_DETAIL = "gtfs_detail"
        const val KEY_ERROR_MESSAGE = "gtfs_error_message"
        const val KEY_ROUTE_COUNT = "gtfs_route_count"
        const val KEY_STOP_COUNT = "gtfs_stop_count"
        const val KEY_TRIP_COUNT = "gtfs_trip_count"

        const val PHASE_CHECKING = "checking"
        const val PHASE_DOWNLOADING = "downloading"
        const val PHASE_PARSING = "parsing"
        const val PHASE_READY = "ready"
        const val PHASE_ERROR = "error"
    }
}
