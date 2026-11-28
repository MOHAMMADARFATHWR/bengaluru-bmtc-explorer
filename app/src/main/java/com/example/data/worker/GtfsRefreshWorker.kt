package com.example.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.gtfs.GtfsSyncManager
import com.example.domain.model.GtfsSyncState
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/**
 * Periodic WorkManager worker that refreshes static Bengaluru GTFS data in the background
 * when unmetered network connectivity is available.
 */
@HiltWorker
class GtfsRefreshWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val gtfsSyncManager: GtfsSyncManager
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val resultState = gtfsSyncManager.performDownloadExtractAndParse()
            if (resultState is GtfsSyncState.Error) {
                Result.retry()
            } else {
                Result.success()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "bmtc_gtfs_weekly_refresh"
    }
}
