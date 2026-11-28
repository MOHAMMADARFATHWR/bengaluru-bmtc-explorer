package com.example.data.repository

import com.example.data.gtfs.GtfsSyncManager
import com.example.data.local.GtfsDao
import com.example.data.local.RouteEntity
import com.example.data.local.TripEntity
import com.example.data.remote.GtfsRealtimeClient
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.FeedStatus
import com.example.domain.model.FleetAnalytics
import com.example.domain.model.GtfsSyncState
import com.example.domain.model.LatLngPoint
import com.example.domain.model.LiveVehicle
import com.example.domain.model.MetroStation
import com.example.domain.model.MetroStationDetail
import com.example.domain.model.RouteDetail
import com.example.domain.model.RouteDirectionSchedule
import com.example.domain.model.RouteLiveCount
import com.example.domain.model.RouteSummary
import com.example.domain.model.ServiceCategory
import com.example.domain.model.StopArrival
import com.example.domain.model.StopDetail
import com.example.domain.model.StopSummary
import com.example.domain.model.TerminusSummary
import com.example.domain.model.TripUpdateEta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.cos

@Singleton
class TransitRepositoryImpl @Inject constructor(
    private val gtfsSyncManager: GtfsSyncManager,
    private val gtfsDao: GtfsDao,
    private val realtimeClient: GtfsRealtimeClient
) : TransitRepository {

    override val gtfsSyncState: StateFlow<GtfsSyncState> = gtfsSyncManager.syncState

    private val _liveVehicles = MutableStateFlow<List<LiveVehicle>>(emptyList())
    override val liveVehicles: StateFlow<List<LiveVehicle>> = _liveVehicles.asStateFlow()

    private val _feedStatus = MutableStateFlow(FeedStatus())
    override val feedStatus: StateFlow<FeedStatus> = _feedStatus.asStateFlow()

    // In-memory O(1) lookup caches populated once static GTFS is ready
    @Volatile
    private var routeById: Map<String, RouteEntity> = emptyMap()

    @Volatile
    private var tripById: Map<String, TripEntity> = emptyMap()

    // Latest trip updates grouped by stopId for sub-millisecond arrival board lookup
    @Volatile
    private var tripUpdatesByStop: Map<String, List<TripUpdateEta>> = emptyMap()

    override suspend fun initializeGtfs(forceRefresh: Boolean) {
        gtfsSyncManager.enqueueGtfsImport(forceRefresh)
        val state = gtfsSyncManager.syncState.first {
            it is GtfsSyncState.Ready || it is GtfsSyncState.Error
        }
        if (state is GtfsSyncState.Ready) {
            warmUpLookupCaches(forceReload = forceRefresh)
        }
    }

    private suspend fun warmUpLookupCaches(forceReload: Boolean = false) = withContext(Dispatchers.IO) {
        if (!forceReload && routeById.isNotEmpty() && tripById.isNotEmpty()) return@withContext
        val routes = gtfsDao.getAllRoutes()
        val trips = gtfsDao.getAllTrips()
        routeById = routes.associateBy { it.routeId }
        tripById = trips.associateBy { it.tripId }
    }

    override fun startLivePolling(): Flow<Unit> = flow {
        while (true) {
            refreshLiveFeeds()
            emit(Unit)
            delay(12_000L) // Poll every 12 seconds matching GTFS-RT refresh cadence
        }
    }

    override suspend fun refreshLiveFeeds() = withContext(Dispatchers.IO) {
        if (routeById.isEmpty() && gtfsSyncManager.syncState.value is GtfsSyncState.Ready) {
            warmUpLookupCaches()
        }
        val localRoutes = routeById
        val localTrips = tripById

        try {
            coroutineScope {
                val vehiclesDeferred = async { realtimeClient.fetchVehiclePositions() }
                val updatesDeferred = async { runCatching { realtimeClient.fetchTripUpdates() }.getOrNull() }

                val vehicleSnapshot = vehiclesDeferred.await()
                val tripUpdatesSnapshot = updatesDeferred.await()

                // Enrich 2,000-4,000+ raw vehicle positions in O(1) per vehicle
                val enriched = ArrayList<LiveVehicle>(vehicleSnapshot.vehicles.size)
                for (raw in vehicleSnapshot.vehicles) {
                    val trip = if (raw.tripId.isNotEmpty()) localTrips[raw.tripId] else null
                    val resolvedRouteId = raw.routeId.ifEmpty { trip?.routeId ?: "" }
                    val route = if (resolvedRouteId.isNotEmpty()) localRoutes[resolvedRouteId] else null

                    val shortName = route?.shortName
                        ?: resolvedRouteId.takeIf { it.isNotBlank() }
                        ?: raw.label.takeIf { it.isNotBlank() }
                        ?: "BMTC"
                    val longName = route?.longName ?: ""
                    val category = route?.let {
                        runCatching { ServiceCategory.valueOf(it.category) }.getOrNull()
                    } ?: ServiceCategory.classify(shortName, longName)

                    val headsign = trip?.tripHeadsign?.takeIf { it.isNotBlank() }
                        ?: longName.substringAfterLast(" - ").substringAfterLast(" to ").trim()

                    enriched.add(
                        LiveVehicle(
                            vehicleId = raw.vehicleId,
                            label = raw.label,
                            lat = raw.lat,
                            lng = raw.lng,
                            bearing = raw.bearing,
                            speedKmh = (raw.speedMps * 3.6f).coerceAtLeast(0f),
                            tripId = raw.tripId,
                            routeId = resolvedRouteId,
                            routeShortName = shortName,
                            routeLongName = longName,
                            headsign = headsign,
                            category = category,
                            timestampEpochSec = raw.timestampEpochSec,
                            stopId = raw.stopId,
                            occupancyStatus = raw.occupancyStatus
                        )
                    )
                }

                _liveVehicles.value = enriched

                if (tripUpdatesSnapshot != null) {
                    tripUpdatesByStop = tripUpdatesSnapshot.updates.groupBy { it.stopId }
                }

                val status = realtimeClient.fetchStatus(
                    fallbackVehicleCount = enriched.size,
                    fallbackTripCount = tripUpdatesSnapshot?.updates?.size ?: 0
                )
                _feedStatus.value = status.copy(
                    activeVehicleCount = enriched.size,
                    isOffline = false
                )
            }
        } catch (e: Exception) {
            _feedStatus.value = _feedStatus.value.copy(
                isHealthy = false,
                isOffline = true,
                statusMessage = "Offline or feed unavailable (${e.message?.take(48) ?: "network error"})"
            )
        }
    }

    override suspend fun searchRoutes(query: String, category: ServiceCategory): List<RouteSummary> =
        withContext(Dispatchers.IO) {
            val activeCounts = countVehiclesByRoute()
            val entities = gtfsDao.searchRoutes(
                query = query.trim(),
                category = if (category == ServiceCategory.ALL) "ALL" else category.name,
                limit = 400
            )
            entities.map { it.toSummary(activeCounts[it.routeId] ?: 0) }
                .sortedWith(compareByDescending<RouteSummary> { it.activeBusCount }.thenBy { it.shortName })
        }

    override suspend fun getAllRoutesWithCounts(): List<RouteSummary> = withContext(Dispatchers.IO) {
        val activeCounts = countVehiclesByRoute()
        val entities = if (routeById.isNotEmpty()) routeById.values else gtfsDao.getAllRoutes()
        entities.map { it.toSummary(activeCounts[it.routeId] ?: 0) }
            .sortedBy { it.shortName }
    }

    override suspend fun getRouteDetail(routeId: String): RouteDetail? = withContext(Dispatchers.IO) {
        val routeEntity = routeById[routeId] ?: gtfsDao.getRouteById(routeId) ?: return@withContext null
        val trips = gtfsDao.getTripsForRoute(routeId)
        val liveOnRoute = _liveVehicles.value.filter {
            it.routeId == routeId || it.routeShortName.equals(routeEntity.shortName, ignoreCase = true)
        }

        val groupedByDir = trips.groupBy { it.directionId }
        val directions = groupedByDir.entries.sortedBy { it.key }.mapNotNull { (dirId, dirTrips) ->
            // Prefer a trip that has a shape_id and stop_times
            val sampleTrip = dirTrips.firstOrNull { it.shapeId.isNotBlank() } ?: dirTrips.firstOrNull()
                ?: return@mapNotNull null

            val shapePoints = if (sampleTrip.shapeId.isNotBlank()) {
                gtfsDao.getShapePoints(sampleTrip.shapeId)
                    .map { LatLngPoint(it.shapePtLat, it.shapePtLon) }
            } else {
                emptyList()
            }

            val stops = gtfsDao.getOrderedStopsForTrip(sampleTrip.tripId).map { tuple ->
                StopSummary(
                    stopId = tuple.stopId,
                    stopCode = tuple.stopCode,
                    stopName = tuple.stopName,
                    lat = tuple.stopLat,
                    lng = tuple.stopLon,
                    sequence = tuple.stopSequence
                )
            }

            val fallbackShape = if (shapePoints.isEmpty() && stops.size >= 2) {
                stops.map { LatLngPoint(it.lat, it.lng) }
            } else {
                shapePoints
            }

            val departures = gtfsDao.getRouteDepartureTimes(routeId, dirId)
                .map { BengaluruTransitReference.formatGtfsTimeShort(it) }
                .distinct()

            val headsign = sampleTrip.tripHeadsign.ifBlank {
                if (stops.size >= 2) "${stops.first().stopName} → ${stops.last().stopName}"
                else routeEntity.longName
            }

            RouteDirectionSchedule(
                directionId = dirId,
                headsign = headsign,
                shapePoints = fallbackShape,
                stops = stops,
                scheduledDepartures = departures
            )
        }

        RouteDetail(
            route = routeEntity.toSummary(liveOnRoute.size),
            directions = directions,
            activeVehicles = liveOnRoute
        )
    }

    override suspend fun getNearbyStops(
        lat: Double,
        lng: Double,
        radiusMeters: Double,
        limit: Int
    ): List<StopSummary> = withContext(Dispatchers.IO) {
        val latDelta = radiusMeters / 111_000.0
        val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.2)
        val lonDelta = radiusMeters / (111_000.0 * cosLat)

        val candidates = gtfsDao.getStopsInBoundingBox(
            minLat = lat - latDelta,
            maxLat = lat + latDelta,
            minLon = lng - lonDelta,
            maxLon = lng + lonDelta,
            limit = limit * 4
        )

        candidates.mapNotNull { stop ->
            val dist = BengaluruTransitReference.distanceMeters(lat, lng, stop.stopLat, stop.stopLon)
            if (dist <= radiusMeters * 1.25) {
                StopSummary(
                    stopId = stop.stopId,
                    stopCode = stop.stopCode,
                    stopName = stop.stopName,
                    lat = stop.stopLat,
                    lng = stop.stopLon,
                    distanceMeters = dist
                )
            } else {
                null
            }
        }.sortedBy { it.distanceMeters ?: Float.MAX_VALUE }
            .take(limit)
    }

    override suspend fun searchStops(
        query: String,
        userLat: Double?,
        userLng: Double?,
        nearbyOnly: Boolean
    ): List<StopSummary> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() && nearbyOnly) {
            val lat = userLat ?: BengaluruTransitReference.DEFAULT_CENTER_LAT
            val lng = userLng ?: BengaluruTransitReference.DEFAULT_CENTER_LNG
            return@withContext getNearbyStops(lat, lng, radiusMeters = 2200.0, limit = 60)
        }

        val matches = gtfsDao.searchStops(trimmed, limit = 150)
        matches.map { stop ->
            val dist = if (userLat != null && userLng != null) {
                BengaluruTransitReference.distanceMeters(userLat, userLng, stop.stopLat, stop.stopLon)
            } else null
            StopSummary(
                stopId = stop.stopId,
                stopCode = stop.stopCode,
                stopName = stop.stopName,
                lat = stop.stopLat,
                lng = stop.stopLon,
                distanceMeters = dist
            )
        }.let { list ->
            if (nearbyOnly && userLat != null && userLng != null) {
                list.sortedBy { it.distanceMeters ?: Float.MAX_VALUE }
            } else list
        }
    }

    override suspend fun getStopDetail(stopId: String): StopDetail? = withContext(Dispatchers.IO) {
        val stop = gtfsDao.getStopById(stopId) ?: return@withContext null
        val activeCounts = countVehiclesByRoute()
        val servingRoutes = gtfsDao.getRoutesServingStop(stopId)
            .map { it.toSummary(activeCounts[it.routeId] ?: 0) }

        val nowEpochSec = System.currentTimeMillis() / 1000L
        val cal = Calendar.getInstance()
        val nowSecondsOfDay = cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)

        val timeFmt = SimpleDateFormat("HH:mm", Locale.US)

        // 1. Live arrivals from GTFS-RT TripUpdates
        val liveUpdates = tripUpdatesByStop[stopId].orEmpty()
        val seenTripIds = HashSet<String>(liveUpdates.size * 2)
        val combinedArrivals = ArrayList<StopArrival>()

        for (upd in liveUpdates) {
            val etaSec = upd.arrivalEpochSec - nowEpochSec
            if (etaSec < -120 || etaSec > 7200) continue
            seenTripIds.add(upd.tripId)
            val trip = tripById[upd.tripId]
            val route = routeById[upd.routeId.ifEmpty { trip?.routeId ?: "" }]
            val shortName = route?.shortName ?: upd.routeId.ifEmpty { "BMTC" }
            val longName = route?.longName ?: ""
            val category = route?.let {
                runCatching { ServiceCategory.valueOf(it.category) }.getOrNull()
            } ?: ServiceCategory.classify(shortName, longName)

            combinedArrivals.add(
                StopArrival(
                    routeId = route?.routeId ?: upd.routeId,
                    routeShortName = shortName,
                    routeLongName = longName,
                    headsign = trip?.tripHeadsign?.ifBlank { longName } ?: longName,
                    category = category,
                    tripId = upd.tripId,
                    vehicleId = upd.vehicleId.takeIf { it.isNotBlank() },
                    scheduledTimeFormatted = timeFmt.format(Date(upd.arrivalEpochSec * 1000L)),
                    etaMinutes = (etaSec / 60L).toInt().coerceAtLeast(0),
                    delaySeconds = upd.delaySeconds,
                    isLive = true
                )
            )
        }

        // 2. Scheduled arrivals from Room stop_times.txt (next 2 hours)
        val scheduled = gtfsDao.getScheduledArrivalsForStop(
            stopId = stopId,
            fromSeconds = nowSecondsOfDay - 120,
            toSeconds = nowSecondsOfDay + 7200,
            limit = 50
        )

        for (item in scheduled) {
            if (item.tripId in seenTripIds) continue
            val etaMinutes = ((item.arrivalSeconds - nowSecondsOfDay) / 60).coerceAtLeast(0)
            val category = runCatching { ServiceCategory.valueOf(item.category) }
                .getOrDefault(ServiceCategory.ORDINARY)
            combinedArrivals.add(
                StopArrival(
                    routeId = item.routeId,
                    routeShortName = item.shortName,
                    routeLongName = item.longName,
                    headsign = item.tripHeadsign.ifBlank { item.longName },
                    category = category,
                    tripId = item.tripId,
                    vehicleId = null,
                    scheduledTimeFormatted = BengaluruTransitReference.formatGtfsTimeShort(item.arrivalTime),
                    etaMinutes = etaMinutes,
                    delaySeconds = null,
                    isLive = false
                )
            )
        }

        val sortedArrivals = combinedArrivals.sortedWith(
            compareByDescending<StopArrival> { it.isLive }
                .thenBy { it.etaMinutes ?: Int.MAX_VALUE }
        )

        StopDetail(
            stop = StopSummary(
                stopId = stop.stopId,
                stopCode = stop.stopCode,
                stopName = stop.stopName,
                lat = stop.stopLat,
                lng = stop.stopLon
            ),
            servingRoutes = servingRoutes,
            arrivals = sortedArrivals
        )
    }

    override suspend fun getMetroStationDetail(station: MetroStation): MetroStationDetail =
        withContext(Dispatchers.IO) {
            val nearbyStops = getNearbyStops(
                lat = station.lat,
                lng = station.lng,
                radiusMeters = 550.0,
                limit = 12
            )
            val activeCounts = countVehiclesByRoute()
            val latDelta = 550.0 / 111_000.0
            val lonDelta = 550.0 / (111_000.0 * cos(Math.toRadians(station.lat)))

            val routes = gtfsDao.getRoutesInBoundingBox(
                minLat = station.lat - latDelta,
                maxLat = station.lat + latDelta,
                minLon = station.lng - lonDelta,
                maxLon = station.lng + lonDelta,
                limit = 120
            ).map { it.toSummary(activeCounts[it.routeId] ?: 0) }

            val feederRoutes = routes.filter { it.category == ServiceCategory.METRO_FEEDER }
                .sortedByDescending { it.activeBusCount }
            val trunkRoutes = routes.filter { it.category != ServiceCategory.METRO_FEEDER }
                .sortedByDescending { it.activeBusCount }

            MetroStationDetail(
                station = station,
                nearbyStops = nearbyStops,
                feederRoutes = feederRoutes,
                trunkRoutes = trunkRoutes
            )
        }

    override suspend fun getTerminiSummaries(): List<TerminusSummary> = withContext(Dispatchers.IO) {
        val vehicles = _liveVehicles.value
        val activeCounts = countVehiclesByRoute()

        BengaluruTransitReference.majorTermini.map { info ->
            val latDelta = 650.0 / 111_000.0
            val lonDelta = 650.0 / (111_000.0 * cos(Math.toRadians(info.lat)))

            val nearbyLive = vehicles.filter { v ->
                BengaluruTransitReference.distanceMeters(info.lat, info.lng, v.lat, v.lng) <= 750f
            }

            val servingRoutes = gtfsDao.getRoutesInBoundingBox(
                minLat = info.lat - latDelta,
                maxLat = info.lat + latDelta,
                minLon = info.lng - lonDelta,
                maxLon = info.lng + lonDelta,
                limit = 150
            ).map { it.toSummary(activeCounts[it.routeId] ?: 0) }
                .sortedByDescending { it.activeBusCount }

            TerminusSummary(
                info = info,
                nearbyLiveBuses = nearbyLive.size,
                servingRouteCount = servingRoutes.size,
                topRoutes = servingRoutes.take(8),
                liveBuses = nearbyLive.take(25)
            )
        }
    }

    override fun computeFleetAnalytics(vehicles: List<LiveVehicle>, status: FeedStatus): FleetAnalytics {
        var ordinary = 0
        var vajra = 0
        var vayu = 0
        var feeder = 0
        var speedSum = 0f
        var speedSamples = 0

        val byRoute = HashMap<String, MutableList<LiveVehicle>>()

        for (v in vehicles) {
            when (v.category) {
                ServiceCategory.ORDINARY, ServiceCategory.ALL -> ordinary++
                ServiceCategory.VAJRA_AC -> vajra++
                ServiceCategory.VAYU_VAJRA -> vayu++
                ServiceCategory.METRO_FEEDER -> feeder++
            }
            if (v.speedKmh > 0.5f && v.speedKmh < 120f) {
                speedSum += v.speedKmh
                speedSamples++
            }
            val key = v.routeId.ifEmpty { v.routeShortName }
            byRoute.getOrPut(key) { ArrayList() }.add(v)
        }

        val topRoutes = byRoute.entries
            .sortedByDescending { it.value.size }
            .take(10)
            .map { (key, list) ->
                val sample = list.first()
                RouteLiveCount(
                    routeId = sample.routeId.ifEmpty { key },
                    shortName = sample.routeShortName,
                    longName = sample.routeLongName,
                    category = sample.category,
                    liveCount = list.size
                )
            }

        return FleetAnalytics(
            totalActiveBuses = vehicles.size,
            activeRoutesCount = byRoute.size,
            ordinaryCount = ordinary,
            vajraCount = vajra,
            vayuVajraCount = vayu,
            metroFeederCount = feeder,
            topRoutes = topRoutes,
            averageSpeedKmh = if (speedSamples > 0) speedSum / speedSamples else 0f,
            feedStatus = status
        )
    }

    private fun countVehiclesByRoute(): Map<String, Int> {
        val counts = HashMap<String, Int>()
        for (v in _liveVehicles.value) {
            if (v.routeId.isNotEmpty()) {
                counts[v.routeId] = (counts[v.routeId] ?: 0) + 1
            }
        }
        return counts
    }

    private fun RouteEntity.toSummary(activeCount: Int): RouteSummary {
        val cat = runCatching { ServiceCategory.valueOf(category) }
            .getOrDefault(ServiceCategory.ORDINARY)
        return RouteSummary(
            routeId = routeId,
            shortName = shortName,
            longName = longName,
            category = cat,
            activeBusCount = activeCount
        )
    }
}
