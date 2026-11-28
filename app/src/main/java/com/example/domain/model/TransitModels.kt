package com.example.domain.model

import androidx.compose.runtime.Immutable

/**
 * Service categories matching BMTC's operational fleet and the web explorer filters.
 */
enum class ServiceCategory(
    val displayName: String,
    val shortLabel: String,
    val colorHex: String,
    val markerIconId: String
) {
    ALL("All Buses", "All", "#0B3C5D", "bus_ordinary"),
    ORDINARY("Ordinary", "Ordinary", "#1E88E5", "bus_ordinary"),
    VAJRA_AC("Vajra AC", "Vajra AC", "#E53935", "bus_vajra"),
    VAYU_VAJRA("Vayu Vajra (Airport)", "Vayu Vajra", "#00897B", "bus_vayu"),
    METRO_FEEDER("Metro Feeder", "Metro Feeder", "#8E24AA", "bus_feeder");

    companion object {
        /**
         * Classifies a BMTC route into its fleet category from GTFS short_name / long_name.
         */
        fun classify(shortName: String, longName: String = "", agencyId: String = ""): ServiceCategory {
            val s = shortName.trim().uppercase()
            val l = longName.trim().uppercase()
            val a = agencyId.trim().uppercase()

            return when {
                s.startsWith("KIA") || s.contains("VAYU") || l.contains("VAYU VAJRA") ||
                    l.contains("AIRPORT") || s.startsWith("BIAS") -> VAYU_VAJRA

                s.startsWith("MF") || s.startsWith("MBS") || l.contains("FEEDER") ||
                    l.contains("METRO FEEDER") -> METRO_FEEDER

                s.startsWith("V-") || s.startsWith("V ") || s == "V" ||
                    s.startsWith("AC") || s.startsWith("C-") ||
                    l.contains("VAJRA") || a.contains("VAJRA") -> VAJRA_AC

                else -> ORDINARY
            }
        }
    }
}

/**
 * Six bottom-sheet tabs matching https://maps.reclaim.city/bmtc/
 */
enum class ExplorerTab(val title: String) {
    BUS_ROUTES("Bus routes"),
    ROUTE_NUMBERS("Route numbers"),
    BUS_STOPS("Bus stops"),
    NAMMA_METRO("Namma Metro"),
    TERMINI("Termini"),
    DASHBOARD("Dashboard")
}

@Immutable
data class LatLngPoint(
    val lat: Double,
    val lng: Double
)

@Immutable
data class LiveVehicle(
    val vehicleId: String,
    val label: String,
    val lat: Double,
    val lng: Double,
    val bearing: Float,
    val speedKmh: Float,
    val tripId: String,
    val routeId: String,
    val routeShortName: String,
    val routeLongName: String,
    val headsign: String,
    val category: ServiceCategory,
    val timestampEpochSec: Long,
    val stopId: String,
    val occupancyStatus: String = ""
)

@Immutable
data class TripUpdateEta(
    val tripId: String,
    val routeId: String,
    val stopId: String,
    val stopSequence: Int,
    val arrivalEpochSec: Long,
    val departureEpochSec: Long,
    val delaySeconds: Int,
    val vehicleId: String
)

@Immutable
data class FeedStatus(
    val isHealthy: Boolean = false,
    val lastSyncEpochSec: Long = 0L,
    val feedTimestampEpochSec: Long = 0L,
    val activeVehicleCount: Int = 0,
    val tripUpdateCount: Int = 0,
    val statusMessage: String = "Connecting to BMTC live feed…",
    val isOffline: Boolean = false
)

sealed interface GtfsSyncState {
    data object Checking : GtfsSyncState
    data class Downloading(val progress: Float, val message: String) : GtfsSyncState
    data class Parsing(val stage: String, val progress: Float, val detail: String) : GtfsSyncState
    data class Ready(
        val routeCount: Int,
        val stopCount: Int,
        val tripCount: Int,
        val lastUpdatedEpochMs: Long
    ) : GtfsSyncState
    data class Error(val message: String) : GtfsSyncState
}

@Immutable
data class RouteSummary(
    val routeId: String,
    val shortName: String,
    val longName: String,
    val category: ServiceCategory,
    val activeBusCount: Int = 0
)

@Immutable
data class RouteDirectionSchedule(
    val directionId: Int,
    val headsign: String,
    val shapePoints: List<LatLngPoint>,
    val stops: List<StopSummary>,
    val scheduledDepartures: List<String>
)

@Immutable
data class RouteDetail(
    val route: RouteSummary,
    val directions: List<RouteDirectionSchedule>,
    val activeVehicles: List<LiveVehicle>
)

@Immutable
data class StopSummary(
    val stopId: String,
    val stopCode: String,
    val stopName: String,
    val lat: Double,
    val lng: Double,
    val distanceMeters: Float? = null,
    val sequence: Int = 0
)

@Immutable
data class StopArrival(
    val routeId: String,
    val routeShortName: String,
    val routeLongName: String,
    val headsign: String,
    val category: ServiceCategory,
    val tripId: String,
    val vehicleId: String?,
    val scheduledTimeFormatted: String,
    val etaMinutes: Int?,
    val delaySeconds: Int?,
    val isLive: Boolean
)

@Immutable
data class StopDetail(
    val stop: StopSummary,
    val servingRoutes: List<RouteSummary>,
    val arrivals: List<StopArrival>
)

enum class MetroLineColor(val lineName: String, val colorHex: String) {
    PURPLE("Purple Line", "#7B1FA2"),
    GREEN("Green Line", "#2E7D32"),
    YELLOW("Yellow Line", "#F9A825")
}

@Immutable
data class MetroStation(
    val id: String,
    val name: String,
    val line: MetroLineColor,
    val lat: Double,
    val lng: Double,
    val isInterchange: Boolean = false
)

@Immutable
data class MetroStationDetail(
    val station: MetroStation,
    val nearbyStops: List<StopSummary>,
    val feederRoutes: List<RouteSummary>,
    val trunkRoutes: List<RouteSummary>
)

@Immutable
data class TerminusInfo(
    val id: String,
    val name: String,
    val shortCode: String,
    val area: String,
    val lat: Double,
    val lng: Double,
    val description: String,
    val searchKeywords: List<String>
)

@Immutable
data class TerminusSummary(
    val info: TerminusInfo,
    val nearbyLiveBuses: Int,
    val servingRouteCount: Int,
    val topRoutes: List<RouteSummary>,
    val liveBuses: List<LiveVehicle>
)

@Immutable
data class RouteLiveCount(
    val routeId: String,
    val shortName: String,
    val longName: String,
    val category: ServiceCategory,
    val liveCount: Int
)

@Immutable
data class FleetAnalytics(
    val totalActiveBuses: Int = 0,
    val activeRoutesCount: Int = 0,
    val ordinaryCount: Int = 0,
    val vajraCount: Int = 0,
    val vayuVajraCount: Int = 0,
    val metroFeederCount: Int = 0,
    val topRoutes: List<RouteLiveCount> = emptyList(),
    val averageSpeedKmh: Float = 0f,
    val feedStatus: FeedStatus = FeedStatus()
)
