package com.example.data.gtfs

import android.content.Context
import androidx.room.withTransaction
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.data.local.BmtcDatabase
import com.example.data.local.CalendarDateEntity
import com.example.data.local.CalendarEntity
import com.example.data.local.GtfsDao
import com.example.data.local.GtfsPreferences
import com.example.data.local.RouteEntity
import com.example.data.local.ShapePointEntity
import com.example.data.local.StopEntity
import com.example.data.local.StopTimeEntity
import com.example.data.local.TripEntity
import com.example.data.worker.GtfsImportWorker
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.GtfsSyncState
import com.example.domain.model.ServiceCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Coordinates the WorkManager-backed Bengaluru GTFS pipeline:
 * 1. Enqueues [GtfsImportWorker] with network constraints & exponential backoff
 * 2. Downloads `bengaluru.zip` (with GitHub mirror fallbacks)
 * 3. Safely extracts GTFS `.txt` CSV files into cache storage
 * 4. Streams each CSV table into Room via [StreamingCsvReader] in batched transactions
 *    while publishing progress updates through DataStore ([GtfsPreferences]).
 */
@Singleton
class GtfsSyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val database: BmtcDatabase,
    private val gtfsDao: GtfsDao,
    private val preferences: GtfsPreferences
) {
    private val syncMutex = Mutex()
    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var observationJob: Job? = null

    /**
     * Reactive GTFS sync progress & readiness backed directly by DataStore.
     */
    val syncState: StateFlow<GtfsSyncState> = preferences.syncStateFlow
        .stateIn(
            scope = managerScope,
            started = SharingStarted.Eagerly,
            initialValue = GtfsSyncState.Checking
        )

    companion object {
        val GTFS_URLS = listOf(
            "https://maps.reclaim.city/gtfs/bengaluru.zip",
            "https://raw.githubusercontent.com/reclaimchennai/India_GTFS/main/bengaluru/bengaluru.zip",
            "https://raw.githubusercontent.com/reclaimchennai/India_GTFS/master/bengaluru/bengaluru.zip",
            "https://github.com/Vonter/bmtc-gtfs/releases/latest/download/bmtc.zip"
        )
        private const val BATCH_SIZE = 2500
    }

    /**
     * Checks local Room cache first; if missing or [forceRefresh] is true,
     * enqueues [GtfsImportWorker] via WorkManager and persists progress in DataStore.
     */
    suspend fun enqueueGtfsImport(forceRefresh: Boolean = false) {
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                val meta = preferences.getMetadata()
                if (meta.isReady) {
                    val routeCount = gtfsDao.getRouteCount()
                    val stopCount = gtfsDao.getStopCount()
                    if (routeCount > 0 && stopCount > 0) {
                        preferences.updateProgress(
                            GtfsSyncState.Ready(
                                routeCount = routeCount,
                                stopCount = stopCount,
                                tripCount = meta.tripCount,
                                lastUpdatedEpochMs = meta.lastSyncedEpochMs
                            )
                        )
                        return@withContext
                    }
                }
            }

            preferences.updateProgress(
                GtfsSyncState.Downloading(
                    progress = 0.02f,
                    message = "Scheduling Bengaluru bus network download…"
                )
            )

            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<GtfsImportWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()

            val workManager = WorkManager.getInstance(context)
            workManager.enqueueUniqueWork(
                GtfsImportWorker.UNIQUE_IMPORT_WORK_NAME,
                if (forceRefresh) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                request
            )

            observeWorkStatus(workManager)
        }
    }

    private fun observeWorkStatus(workManager: WorkManager) {
        observationJob?.cancel()
        observationJob = managerScope.launch {
            workManager.getWorkInfosForUniqueWorkFlow(GtfsImportWorker.UNIQUE_IMPORT_WORK_NAME)
                .collect { workInfos ->
                    val info = workInfos.firstOrNull() ?: return@collect
                    when (info.state) {
                        WorkInfo.State.ENQUEUED,
                        WorkInfo.State.BLOCKED -> {
                            if (syncState.value !is GtfsSyncState.Ready) {
                                preferences.updateProgress(
                                    GtfsSyncState.Downloading(
                                        progress = 0.03f,
                                        message = "Waiting for network connection to download GTFS…"
                                    )
                                )
                            }
                        }

                        WorkInfo.State.FAILED,
                        WorkInfo.State.CANCELLED -> {
                            val existingRoutes = runCatching { gtfsDao.getRouteCount() }.getOrDefault(0)
                            val existingStops = runCatching { gtfsDao.getStopCount() }.getOrDefault(0)
                            if (existingRoutes > 0 && existingStops > 0) {
                                val meta = preferences.getMetadata()
                                preferences.updateProgress(
                                    GtfsSyncState.Ready(
                                        routeCount = existingRoutes,
                                        stopCount = existingStops,
                                        tripCount = meta.tripCount,
                                        lastUpdatedEpochMs = meta.lastSyncedEpochMs
                                    )
                                )
                            } else {
                                val err = info.outputData.getString(GtfsImportWorker.KEY_ERROR_MESSAGE)
                                    ?: "Failed to download Bengaluru bus network data."
                                preferences.updateProgress(GtfsSyncState.Error(err))
                            }
                        }

                        else -> Unit
                    }
                }
        }
    }

    /**
     * Executed inside [GtfsImportWorker] (or [com.example.data.worker.GtfsRefreshWorker]) to download,
     * extract, and stream-parse the GTFS CSV files into Room.
     */
    suspend fun performDownloadExtractAndParse(
        onProgress: suspend (GtfsSyncState) -> Unit = { preferences.updateProgress(it) }
    ): GtfsSyncState {
        return syncMutex.withLock {
            withContext(Dispatchers.IO) {
                val zipFile = File(context.cacheDir, "bmtc_gtfs.zip")
                val extractDir = File(context.cacheDir, "gtfs_extracted")

                try {
                    // 1. Download GTFS archive
                    downloadGtfsArchive(zipFile) { progress, msg ->
                        onProgress(GtfsSyncState.Downloading(progress, msg))
                    }

                    // 2. Extract ZIP entries into cache directory
                    onProgress(
                        GtfsSyncState.Parsing(
                            stage = "Extracting Archive",
                            progress = 0.05f,
                            detail = "Unpacking Bengaluru GTFS CSV files…"
                        )
                    )
                    val extractedFiles = extractZipSafely(zipFile, extractDir) { count, fileName ->
                        onProgress(
                            GtfsSyncState.Parsing(
                                stage = "Extracting Archive",
                                progress = (0.05f + count * 0.01f).coerceAtMost(0.14f),
                                detail = "Extracted $fileName"
                            )
                        )
                    }

                    // 3. Stream-parse extracted CSV files into Room database
                    parseExtractedFilesIntoRoom(extractedFiles, onProgress)
                } catch (e: Exception) {
                    val existingRoutes = runCatching { gtfsDao.getRouteCount() }.getOrDefault(0)
                    val existingStops = runCatching { gtfsDao.getStopCount() }.getOrDefault(0)
                    val fallbackState = if (existingRoutes > 0 && existingStops > 0) {
                        val meta = preferences.getMetadata()
                        GtfsSyncState.Ready(
                            routeCount = existingRoutes,
                            stopCount = existingStops,
                            tripCount = meta.tripCount,
                            lastUpdatedEpochMs = meta.lastSyncedEpochMs
                        )
                    } else {
                        GtfsSyncState.Error(
                            e.localizedMessage ?: "Failed to download or parse Bengaluru GTFS data."
                        )
                    }
                    onProgress(fallbackState)
                    fallbackState
                } finally {
                    zipFile.delete()
                    extractDir.deleteRecursively()
                }
            }
        }
    }

    private suspend fun downloadGtfsArchive(
        destination: File,
        onProgress: suspend (Float, String) -> Unit
    ) {
        var lastError: Exception? = null
        for ((index, url) in GTFS_URLS.withIndex()) {
            try {
                val sourceLabel = if (index == 0) "Reclaim City" else "GitHub GTFS Mirror"
                onProgress(0.05f, "Downloading Bengaluru GTFS from $sourceLabel…")

                val request = Request.Builder().url(url).build()
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} from $url")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty GTFS response body")
                    val totalBytes = body.contentLength()
                    var downloadedBytes = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(destination).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var bytesRead: Int
                            var lastEmittedPct = -1
                            while (input.read(buffer).also { bytesRead = it } != -1) {
                                output.write(buffer, 0, bytesRead)
                                downloadedBytes += bytesRead
                                if (totalBytes > 0) {
                                    val pct = ((downloadedBytes * 100) / totalBytes).toInt()
                                    if (pct != lastEmittedPct && pct % 5 == 0) {
                                        lastEmittedPct = pct
                                        val mbDone = downloadedBytes / (1024f * 1024f)
                                        val mbTotal = totalBytes / (1024f * 1024f)
                                        onProgress(
                                            (downloadedBytes.toFloat() / totalBytes).coerceIn(0.05f, 1f),
                                            String.format(
                                                "Downloading bus network (%.1f / %.1f MB)…",
                                                mbDone,
                                                mbTotal
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (destination.exists() && destination.length() > 1024) {
                    return
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Unable to reach any GTFS archive mirror.")
    }

    /**
     * Extracts all `.txt` files from [zipFile] into [targetDir] with Zip Slip path traversal protection.
     */
    suspend fun extractZipSafely(
        zipFile: File,
        targetDir: File,
        onEntryExtracted: suspend (count: Int, fileName: String) -> Unit = { _, _ -> }
    ): Map<String, File> {
        if (targetDir.exists()) targetDir.deleteRecursively()
        targetDir.mkdirs()

        val targetCanonical = targetDir.canonicalPath
        val extracted = HashMap<String, File>()
        var count = 0

        ZipInputStream(BufferedInputStream(FileInputStream(zipFile), 32 * 1024)).use { zis ->
            var entry = zis.nextEntry
            val buffer = ByteArray(16 * 1024)
            while (entry != null) {
                if (!entry.isDirectory) {
                    val fileName = entry.name.substringAfterLast('/').lowercase()
                    if (fileName.endsWith(".txt")) {
                        val outFile = File(targetDir, fileName)
                        if (!outFile.canonicalPath.startsWith(targetCanonical + File.separator)) {
                            throw SecurityException("Blocked unsafe zip entry: ${entry.name}")
                        }
                        FileOutputStream(outFile).use { fos ->
                            var read: Int
                            while (zis.read(buffer).also { read = it } != -1) {
                                fos.write(buffer, 0, read)
                            }
                        }
                        extracted[fileName] = outFile
                        count++
                        onEntryExtracted(count, fileName)
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return extracted
    }

    private suspend fun parseExtractedFilesIntoRoom(
        files: Map<String, File>,
        emitProgress: suspend (GtfsSyncState) -> Unit
    ): GtfsSyncState {
        emitProgress(
            GtfsSyncState.Parsing(
                stage = "Preparing database",
                progress = 0.16f,
                detail = "Clearing previous schedule cache…"
            )
        )
        database.withTransaction {
            gtfsDao.clearAllGtfsData()
        }

        var routeCount = 0
        var stopCount = 0
        var tripCount = 0

        // 1. Routes
        files["routes.txt"]?.let { file ->
            emitProgress(GtfsSyncState.Parsing("Routes", 0.22f, "Streaming BMTC routes…"))
            routeCount = streamCsvBatches(file, BATCH_SIZE) { header, rows ->
                val list = ArrayList<RouteEntity>(rows.size)
                for (row in rows) {
                    val routeId = GtfsCsvParser.getCol(row, header, "route_id")
                    if (routeId.isEmpty()) continue
                    val agencyId = GtfsCsvParser.getCol(row, header, "agency_id").ifEmpty { "BMTC" }
                    val shortName = GtfsCsvParser.getCol(row, header, "route_short_name").ifEmpty { routeId }
                    val longName = GtfsCsvParser.getCol(row, header, "route_long_name")
                    val routeType = GtfsCsvParser.getCol(row, header, "route_type").toIntOrNull() ?: 3
                    val category = ServiceCategory.classify(shortName, longName, agencyId)
                    list.add(
                        RouteEntity(
                            routeId = routeId,
                            agencyId = agencyId,
                            shortName = shortName,
                            longName = longName,
                            routeType = routeType,
                            category = category.name,
                            colorHex = category.colorHex
                        )
                    )
                }
                if (list.isNotEmpty()) gtfsDao.insertRoutes(list)
            }
        }

        // 2. Stops
        files["stops.txt"]?.let { file ->
            emitProgress(GtfsSyncState.Parsing("Bus Stops", 0.32f, "Streaming Bengaluru bus stops…"))
            stopCount = streamCsvBatches(file, BATCH_SIZE) { header, rows ->
                val list = ArrayList<StopEntity>(rows.size)
                for (row in rows) {
                    val stopId = GtfsCsvParser.getCol(row, header, "stop_id")
                    val lat = GtfsCsvParser.getCol(row, header, "stop_lat").toDoubleOrNull()
                    val lon = GtfsCsvParser.getCol(row, header, "stop_lon").toDoubleOrNull()
                    if (stopId.isEmpty() || lat == null || lon == null) continue
                    val stopCode = GtfsCsvParser.getCol(row, header, "stop_code").ifEmpty { stopId }
                    val stopName = GtfsCsvParser.getCol(row, header, "stop_name").ifEmpty { "Stop $stopId" }
                    list.add(StopEntity(stopId, stopCode, stopName, lat, lon))
                }
                if (list.isNotEmpty()) gtfsDao.insertStops(list)
            }
        }

        // 3. Calendar
        files["calendar.txt"]?.let { file ->
            emitProgress(GtfsSyncState.Parsing("Calendars", 0.40f, "Loading service calendars…"))
            streamCsvBatches(file, BATCH_SIZE) { header, rows ->
                val list = ArrayList<CalendarEntity>(rows.size)
                for (row in rows) {
                    val serviceId = GtfsCsvParser.getCol(row, header, "service_id")
                    if (serviceId.isEmpty()) continue
                    list.add(
                        CalendarEntity(
                            serviceId = serviceId,
                            monday = GtfsCsvParser.getCol(row, header, "monday").toIntOrNull() ?: 1,
                            tuesday = GtfsCsvParser.getCol(row, header, "tuesday").toIntOrNull() ?: 1,
                            wednesday = GtfsCsvParser.getCol(row, header, "wednesday").toIntOrNull() ?: 1,
                            thursday = GtfsCsvParser.getCol(row, header, "thursday").toIntOrNull() ?: 1,
                            friday = GtfsCsvParser.getCol(row, header, "friday").toIntOrNull() ?: 1,
                            saturday = GtfsCsvParser.getCol(row, header, "saturday").toIntOrNull() ?: 1,
                            sunday = GtfsCsvParser.getCol(row, header, "sunday").toIntOrNull() ?: 1,
                            startDate = GtfsCsvParser.getCol(row, header, "start_date"),
                            endDate = GtfsCsvParser.getCol(row, header, "end_date")
                        )
                    )
                }
                if (list.isNotEmpty()) gtfsDao.insertCalendars(list)
            }
        }

        // 4. Calendar Dates
        files["calendar_dates.txt"]?.let { file ->
            streamCsvBatches(file, BATCH_SIZE) { header, rows ->
                val list = ArrayList<CalendarDateEntity>(rows.size)
                for (row in rows) {
                    val serviceId = GtfsCsvParser.getCol(row, header, "service_id")
                    val date = GtfsCsvParser.getCol(row, header, "date")
                    val exceptionType = GtfsCsvParser.getCol(row, header, "exception_type").toIntOrNull() ?: 1
                    if (serviceId.isEmpty() || date.isEmpty()) continue
                    list.add(CalendarDateEntity(serviceId, date, exceptionType))
                }
                if (list.isNotEmpty()) gtfsDao.insertCalendarDates(list)
            }
        }

        // 5. Trips
        files["trips.txt"]?.let { file ->
            emitProgress(GtfsSyncState.Parsing("Trips", 0.50f, "Mapping trips to routes…"))
            tripCount = streamCsvBatches(file, BATCH_SIZE) { header, rows ->
                val list = ArrayList<TripEntity>(rows.size)
                for (row in rows) {
                    val tripId = GtfsCsvParser.getCol(row, header, "trip_id")
                    val routeId = GtfsCsvParser.getCol(row, header, "route_id")
                    if (tripId.isEmpty() || routeId.isEmpty()) continue
                    list.add(
                        TripEntity(
                            tripId = tripId,
                            routeId = routeId,
                            serviceId = GtfsCsvParser.getCol(row, header, "service_id"),
                            tripHeadsign = GtfsCsvParser.getCol(row, header, "trip_headsign"),
                            directionId = GtfsCsvParser.getCol(row, header, "direction_id").toIntOrNull() ?: 0,
                            shapeId = GtfsCsvParser.getCol(row, header, "shape_id")
                        )
                    )
                }
                if (list.isNotEmpty()) gtfsDao.insertTrips(list)
            }
        }

        // 6. Shapes
        files["shapes.txt"]?.let { file ->
            emitProgress(GtfsSyncState.Parsing("Route Shapes", 0.62f, "Building route polylines…"))
            var totalShapePts = 0
            streamCsvBatches(file, BATCH_SIZE) { header, rows ->
                val list = ArrayList<ShapePointEntity>(rows.size)
                for (row in rows) {
                    val shapeId = GtfsCsvParser.getCol(row, header, "shape_id")
                    val lat = GtfsCsvParser.getCol(row, header, "shape_pt_lat").toDoubleOrNull()
                    val lon = GtfsCsvParser.getCol(row, header, "shape_pt_lon").toDoubleOrNull()
                    val seq = GtfsCsvParser.getCol(row, header, "shape_pt_sequence").toIntOrNull()
                    if (shapeId.isEmpty() || lat == null || lon == null || seq == null) continue
                    list.add(ShapePointEntity(shapeId, seq, lat, lon))
                }
                if (list.isNotEmpty()) {
                    gtfsDao.insertShapes(list)
                    totalShapePts += list.size
                    if (totalShapePts % 25000 == 0) {
                        emitProgress(
                            GtfsSyncState.Parsing(
                                "Route Shapes",
                                0.72f,
                                "Indexed ${totalShapePts / 1000}k shape points…"
                            )
                        )
                    }
                }
            }
        }

        // 7. Stop Times
        files["stop_times.txt"]?.let { file ->
            emitProgress(GtfsSyncState.Parsing("Timetables", 0.78f, "Indexing stop arrival schedules…"))
            var totalStopTimes = 0
            streamCsvBatches(file, 4000) { header, rows ->
                val list = ArrayList<StopTimeEntity>(rows.size)
                for (row in rows) {
                    val tripId = GtfsCsvParser.getCol(row, header, "trip_id")
                    val stopId = GtfsCsvParser.getCol(row, header, "stop_id")
                    val seq = GtfsCsvParser.getCol(row, header, "stop_sequence").toIntOrNull()
                    if (tripId.isEmpty() || stopId.isEmpty() || seq == null) continue
                    val arr = GtfsCsvParser.getCol(row, header, "arrival_time")
                    val dep = GtfsCsvParser.getCol(row, header, "departure_time").ifEmpty { arr }
                    val arrSec = BengaluruTransitReference.parseGtfsTimeToSeconds(arr)
                    list.add(StopTimeEntity(tripId, stopId, seq, arr, dep, arrSec))
                }
                if (list.isNotEmpty()) {
                    gtfsDao.insertStopTimes(list)
                    totalStopTimes += list.size
                    if (totalStopTimes % 40000 == 0) {
                        val pct = (0.78f + (totalStopTimes / 1_500_000f) * 0.20f).coerceAtMost(0.98f)
                        emitProgress(
                            GtfsSyncState.Parsing(
                                "Timetables",
                                pct,
                                "Indexed ${totalStopTimes / 1000}k stop timings…"
                            )
                        )
                    }
                }
            }
        }

        val readyState = GtfsSyncState.Ready(
            routeCount = routeCount,
            stopCount = stopCount,
            tripCount = tripCount,
            lastUpdatedEpochMs = System.currentTimeMillis()
        )
        preferences.updateProgress(readyState)
        emitProgress(readyState)
        return readyState
    }

    private suspend fun streamCsvBatches(
        csvFile: File,
        batchSize: Int,
        onBatch: suspend (header: Map<String, Int>, rows: List<List<String>>) -> Unit
    ): Int {
        return StreamingCsvReader(FileInputStream(csvFile)).use { reader ->
            reader.forEachBatch(batchSize) { header, rows ->
                database.withTransaction {
                    onBatch(header, rows)
                }
            }
        }
    }
}
