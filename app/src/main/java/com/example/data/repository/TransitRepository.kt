package com.example.data.repository

import com.example.domain.model.FeedStatus
import com.example.domain.model.FleetAnalytics
import com.example.domain.model.GtfsSyncState
import com.example.domain.model.LiveVehicle
import com.example.domain.model.MetroStation
import com.example.domain.model.MetroStationDetail
import com.example.domain.model.RouteDetail
import com.example.domain.model.RouteSummary
import com.example.domain.model.ServiceCategory
import com.example.domain.model.StopDetail
import com.example.domain.model.StopSummary
import com.example.domain.model.TerminusSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface TransitRepository {
    val gtfsSyncState: StateFlow<GtfsSyncState>
    val liveVehicles: StateFlow<List<LiveVehicle>>
    val feedStatus: StateFlow<FeedStatus>

    suspend fun initializeGtfs(forceRefresh: Boolean = false)
    suspend fun refreshLiveFeeds()
    fun startLivePolling(): Flow<Unit>

    suspend fun searchRoutes(query: String, category: ServiceCategory): List<RouteSummary>
    suspend fun getAllRoutesWithCounts(): List<RouteSummary>
    suspend fun getRouteDetail(routeId: String): RouteDetail?

    suspend fun getNearbyStops(
        lat: Double,
        lng: Double,
        radiusMeters: Double = 1500.0,
        limit: Int = 50
    ): List<StopSummary>

    suspend fun searchStops(
        query: String,
        userLat: Double?,
        userLng: Double?,
        nearbyOnly: Boolean = true
    ): List<StopSummary>
    suspend fun getStopDetail(stopId: String): StopDetail?

    suspend fun getMetroStationDetail(station: MetroStation): MetroStationDetail
    suspend fun getTerminiSummaries(): List<TerminusSummary>
    fun computeFleetAnalytics(vehicles: List<LiveVehicle>, status: FeedStatus): FleetAnalytics
}
