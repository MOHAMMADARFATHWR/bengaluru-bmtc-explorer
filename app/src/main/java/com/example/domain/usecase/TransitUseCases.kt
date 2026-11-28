package com.example.domain.usecase

import com.example.data.repository.TransitRepository
import com.example.domain.model.FeedStatus
import com.example.domain.model.FleetAnalytics
import com.example.domain.model.LiveVehicle
import com.example.domain.model.RouteDetail
import com.example.domain.model.ServiceCategory
import com.example.domain.model.StopDetail
import com.example.domain.model.StopSummary
import javax.inject.Inject

class FilterVehiclesUseCase @Inject constructor() {
    operator fun invoke(
        vehicles: List<LiveVehicle>,
        category: ServiceCategory,
        selectedRouteId: String?,
        searchQuery: String
    ): List<LiveVehicle> {
        val q = searchQuery.trim()
        return vehicles.filter { v ->
            val matchesCategory = category == ServiceCategory.ALL || v.category == category
            val matchesRoute = selectedRouteId == null || v.routeId == selectedRouteId
            val matchesQuery = q.isEmpty() ||
                v.routeShortName.contains(q, ignoreCase = true) ||
                v.routeLongName.contains(q, ignoreCase = true) ||
                v.headsign.contains(q, ignoreCase = true) ||
                v.label.contains(q, ignoreCase = true)
            matchesCategory && matchesRoute && matchesQuery
        }
    }
}

class GetRouteDetailUseCase @Inject constructor(
    private val repository: TransitRepository
) {
    suspend operator fun invoke(routeId: String): RouteDetail? = repository.getRouteDetail(routeId)
}

class GetStopArrivalsUseCase @Inject constructor(
    private val repository: TransitRepository
) {
    suspend operator fun invoke(stopId: String): StopDetail? = repository.getStopDetail(stopId)
}

class GetNearbyStopsUseCase @Inject constructor(
    private val repository: TransitRepository
) {
    suspend operator fun invoke(
        lat: Double,
        lng: Double,
        radiusMeters: Double = 1500.0
    ): List<StopSummary> = repository.getNearbyStops(lat, lng, radiusMeters)
}

class GetFleetAnalyticsUseCase @Inject constructor(
    private val repository: TransitRepository
) {
    operator fun invoke(vehicles: List<LiveVehicle>, status: FeedStatus): FleetAnalytics =
        repository.computeFleetAnalytics(vehicles, status)
}
