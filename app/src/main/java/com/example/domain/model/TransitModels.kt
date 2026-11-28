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

enum class MetroOperationalFilter(val label: String, val shortLabel: String) {
    ALL("All Statuses", "All Metro"),
    ACTIVE("Active Only", "Active"),
    IN_PROGRESS("In Progress Only", "In Progress")
}

enum class MetroLineStatus(val label: String, val isOperational: Boolean) {
    ACTIVE("Active", true),
    PARTIALLY_ACTIVE("Partially Active · In Progress", true),
    UNDER_CONSTRUCTION("In Progress · Under Construction", false),
    PLANNED("In Progress · Phase 3A", false)
}

enum class MetroLineColor(
    val lineName: String,
    val shortName: String,
    val colorHex: String,
    val corridor: String,
    val status: MetroLineStatus
) {
    PURPLE(
        lineName = "Purple Line",
        shortName = "Purple",
        colorHex = "#7B1FA2",
        corridor = "Whitefield (Kadugodi) ↔ Challaghatta",
        status = MetroLineStatus.ACTIVE
    ),
    GREEN(
        lineName = "Green Line",
        shortName = "Green",
        colorHex = "#2E7D32",
        corridor = "Madavara (BIEC) ↔ Silk Institute",
        status = MetroLineStatus.ACTIVE
    ),
    YELLOW(
        lineName = "Yellow Line",
        shortName = "Yellow",
        colorHex = "#F9A825",
        corridor = "RV Road ↔ Bommasandra",
        status = MetroLineStatus.ACTIVE
    ),
    PINK(
        lineName = "Pink Line",
        shortName = "Pink",
        colorHex = "#EC407A",
        corridor = "Kalena Agrahara ↔ Nagawara",
        status = MetroLineStatus.PARTIALLY_ACTIVE
    ),
    BLUE(
        lineName = "Blue Line",
        shortName = "Blue",
        colorHex = "#0288D1",
        corridor = "Central Silk Board ↔ KR Pura ↔ Airport (KIA)",
        status = MetroLineStatus.UNDER_CONSTRUCTION
    ),
    ORANGE(
        lineName = "Orange Line",
        shortName = "Orange",
        colorHex = "#FB8C00",
        corridor = "JP Nagar 4th Phase ↔ Kempapura (Phase 3)",
        status = MetroLineStatus.UNDER_CONSTRUCTION
    ),
    RED(
        lineName = "Red Line",
        shortName = "Red",
        colorHex = "#D32F2F",
        corridor = "Hebbal ↔ Sarjapur (Phase 3A)",
        status = MetroLineStatus.PLANNED
    );

    val activeSourceId: String get() = "bmtc-metro-${name.lowercase()}-active-src"
    val inProgressSourceId: String get() = "bmtc-metro-${name.lowercase()}-progress-src"
    val activeLayerId: String get() = "bmtc-metro-${name.lowercase()}-active-lyr"
    val inProgressLayerId: String get() = "bmtc-metro-${name.lowercase()}-progress-lyr"

    fun matchesFilter(filter: MetroOperationalFilter): Boolean = when (filter) {
        MetroOperationalFilter.ALL -> true
        MetroOperationalFilter.ACTIVE -> status == MetroLineStatus.ACTIVE || status == MetroLineStatus.PARTIALLY_ACTIVE
        MetroOperationalFilter.IN_PROGRESS -> status != MetroLineStatus.ACTIVE
    }
}

@Immutable
data class MetroStation(
    val id: String,
    val name: String,
    val line: MetroLineColor,
    val lat: Double,
    val lng: Double,
    val isInterchange: Boolean = false,
    val isOperational: Boolean = line.status == MetroLineStatus.ACTIVE
) {
    fun matchesFilter(filter: MetroOperationalFilter): Boolean = when (filter) {
        MetroOperationalFilter.ALL -> true
        MetroOperationalFilter.ACTIVE -> isOperational
        MetroOperationalFilter.IN_PROGRESS -> !isOperational
    }
}

@Immutable
data class MetroLineInfo(
    val line: MetroLineColor,
    val stations: List<MetroStation>,
    val activeSegments: List<List<LatLngPoint>>,
    val inProgressSegments: List<List<LatLngPoint>>
) {
    val activeStationCount: Int get() = stations.count { it.isOperational }
    val inProgressStationCount: Int get() = stations.count { !it.isOperational }
}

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
