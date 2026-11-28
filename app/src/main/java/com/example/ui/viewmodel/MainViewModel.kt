package com.example.ui.viewmodel

import android.annotation.SuppressLint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.TransitRepository
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.ExplorerTab
import com.example.domain.model.FeedStatus
import com.example.domain.model.FleetAnalytics
import com.example.domain.model.GtfsSyncState
import com.example.domain.model.LatLngPoint
import com.example.domain.model.LiveVehicle
import com.example.domain.model.MetroLineColor
import com.example.domain.model.MetroOperationalFilter
import com.example.domain.model.MetroStation
import com.example.domain.model.MetroStationDetail
import com.example.domain.model.RouteDetail
import com.example.domain.model.RouteSummary
import com.example.domain.model.ServiceCategory
import com.example.domain.model.StopDetail
import com.example.domain.model.StopSummary
import com.example.domain.model.TerminusSummary
import com.example.domain.usecase.FilterVehiclesUseCase
import com.example.domain.usecase.GetFleetAnalyticsUseCase
import com.example.domain.usecase.GetRouteDetailUseCase
import com.example.domain.usecase.GetStopArrivalsUseCase
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CameraFocusTarget {
    data class Point(val lat: Double, val lng: Double, val zoom: Double = 14.8) : CameraFocusTarget
    data class Bounds(val points: List<LatLngPoint>) : CameraFocusTarget
    data class ZoomBy(val delta: Double) : CameraFocusTarget
    data object ResetNorth : CameraFocusTarget
}

enum class StopsViewMode(val label: String) {
    NEARBY("Nearby Stops"),
    ALL("All Stops")
}

@OptIn(FlowPreview::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: TransitRepository,
    private val filterVehiclesUseCase: FilterVehiclesUseCase,
    private val getRouteDetailUseCase: GetRouteDetailUseCase,
    private val getStopArrivalsUseCase: GetStopArrivalsUseCase,
    private val getFleetAnalyticsUseCase: GetFleetAnalyticsUseCase,
    private val fusedLocationClient: FusedLocationProviderClient
) : ViewModel() {

    val gtfsSyncState: StateFlow<GtfsSyncState> = repository.gtfsSyncState
    val feedStatus: StateFlow<FeedStatus> = repository.feedStatus

    private val _selectedCategory = MutableStateFlow(ServiceCategory.ALL)
    val selectedCategory: StateFlow<ServiceCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeTab = MutableStateFlow(ExplorerTab.BUS_ROUTES)
    val activeTab: StateFlow<ExplorerTab> = _activeTab.asStateFlow()

    private val _stopsViewMode = MutableStateFlow(StopsViewMode.NEARBY)
    val stopsViewMode: StateFlow<StopsViewMode> = _stopsViewMode.asStateFlow()

    private val _selectedRouteDetail = MutableStateFlow<RouteDetail?>(null)
    val selectedRouteDetail: StateFlow<RouteDetail?> = _selectedRouteDetail.asStateFlow()

    private val _selectedVehicle = MutableStateFlow<LiveVehicle?>(null)
    val selectedVehicle: StateFlow<LiveVehicle?> = _selectedVehicle.asStateFlow()

    private val _isFollowingVehicle = MutableStateFlow(false)
    val isFollowingVehicle: StateFlow<Boolean> = _isFollowingVehicle.asStateFlow()

    private val _selectedStopDetail = MutableStateFlow<StopDetail?>(null)
    val selectedStopDetail: StateFlow<StopDetail?> = _selectedStopDetail.asStateFlow()

    private val _selectedMetroDetail = MutableStateFlow<MetroStationDetail?>(null)
    val selectedMetroDetail: StateFlow<MetroStationDetail?> = _selectedMetroDetail.asStateFlow()

    private val _showMetroOverlay = MutableStateFlow(false)
    val showMetroOverlay: StateFlow<Boolean> = _showMetroOverlay.asStateFlow()

    private val _metroStatusFilter = MutableStateFlow(MetroOperationalFilter.ALL)
    val metroStatusFilter: StateFlow<MetroOperationalFilter> = _metroStatusFilter.asStateFlow()

    private val _selectedMetroLine = MutableStateFlow<MetroLineColor?>(null)
    val selectedMetroLine: StateFlow<MetroLineColor?> = _selectedMetroLine.asStateFlow()

    private val _selectedTerminus = MutableStateFlow<TerminusSummary?>(null)
    val selectedTerminus: StateFlow<TerminusSummary?> = _selectedTerminus.asStateFlow()

    private val _routeList = MutableStateFlow<List<RouteSummary>>(emptyList())
    val routeList: StateFlow<List<RouteSummary>> = _routeList.asStateFlow()

    private val _groupedRouteNumbers = MutableStateFlow<Map<String, List<RouteSummary>>>(emptyMap())
    val groupedRouteNumbers: StateFlow<Map<String, List<RouteSummary>>> = _groupedRouteNumbers.asStateFlow()

    private val _nearbyStops = MutableStateFlow<List<StopSummary>>(emptyList())
    val nearbyStops: StateFlow<List<StopSummary>> = _nearbyStops.asStateFlow()

    private val _autocompleteRoutes = MutableStateFlow<List<RouteSummary>>(emptyList())
    val autocompleteRoutes: StateFlow<List<RouteSummary>> = _autocompleteRoutes.asStateFlow()

    private val _autocompleteStops = MutableStateFlow<List<StopSummary>>(emptyList())
    val autocompleteStops: StateFlow<List<StopSummary>> = _autocompleteStops.asStateFlow()

    private val _terminiSummaries = MutableStateFlow<List<TerminusSummary>>(emptyList())
    val terminiSummaries: StateFlow<List<TerminusSummary>> = _terminiSummaries.asStateFlow()

    private val _userLocation = MutableStateFlow<LatLngPoint?>(null)
    val userLocation: StateFlow<LatLngPoint?> = _userLocation.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(false)
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading.asStateFlow()

    private val _isRefreshingLive = MutableStateFlow(false)
    val isRefreshingLive: StateFlow<Boolean> = _isRefreshingLive.asStateFlow()

    private val _cameraFocusEvent = MutableSharedFlow<CameraFocusTarget>(extraBufferCapacity = 4)
    val cameraFocusEvent: SharedFlow<CameraFocusTarget> = _cameraFocusEvent.asSharedFlow()

    // Base vehicles filtered only by text search so MapLibre Expression filters handle category/route at 60fps
    val mapBaseVehicles: StateFlow<List<LiveVehicle>> = combine(
        repository.liveVehicles,
        _searchQuery
    ) { vehicles, query ->
        filterVehiclesUseCase(
            vehicles = vehicles,
            category = ServiceCategory.ALL,
            selectedRouteId = null,
            searchQuery = query
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Live vehicles filtered by service category, active route filter, and search text (used for live badge & counts)
    val filteredVehicles: StateFlow<List<LiveVehicle>> = combine(
        repository.liveVehicles,
        _selectedCategory,
        _selectedRouteDetail,
        _searchQuery
    ) { vehicles, category, routeDetail, query ->
        filterVehiclesUseCase(
            vehicles = vehicles,
            category = category,
            selectedRouteId = routeDetail?.route?.routeId,
            searchQuery = query
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val fleetAnalytics: StateFlow<FleetAnalytics> = combine(
        repository.liveVehicles,
        repository.feedStatus
    ) { vehicles, status ->
        getFleetAnalyticsUseCase(vehicles, status)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FleetAnalytics())

    init {
        viewModelScope.launch {
            repository.initializeGtfs(forceRefresh = false)
        }

        // Reload static queries whenever GTFS becomes Ready
        gtfsSyncState
            .onEach { state ->
                if (state is GtfsSyncState.Ready) {
                    loadInitialStaticViews()
                }
            }
            .launchIn(viewModelScope)

        // Debounced search updates for Route list, Stop list, and Instant Autocomplete
        combine(
            _searchQuery.debounce(160),
            _selectedCategory,
            _stopsViewMode
        ) { q, cat, stopsMode ->
            Triple(q, cat, stopsMode)
        }
            .distinctUntilChanged()
            .onEach { (q, cat, stopsMode) ->
                if (gtfsSyncState.value is GtfsSyncState.Ready) {
                    val matchedRoutes = repository.searchRoutes(q, cat)
                    _routeList.value = matchedRoutes
                    val loc = _userLocation.value
                    val matchedStops = repository.searchStops(
                        query = q,
                        userLat = loc?.lat,
                        userLng = loc?.lng,
                        nearbyOnly = stopsMode == StopsViewMode.NEARBY
                    )
                    _nearbyStops.value = matchedStops

                    if (q.isNotBlank()) {
                        _autocompleteRoutes.value = repository.searchRoutes(q, ServiceCategory.ALL).take(5)
                        _autocompleteStops.value = repository.searchStops(
                            query = q,
                            userLat = loc?.lat,
                            userLng = loc?.lng,
                            nearbyOnly = false
                        ).take(5)
                    } else {
                        _autocompleteRoutes.value = emptyList()
                        _autocompleteStops.value = emptyList()
                    }
                }
            }
            .launchIn(viewModelScope)

        // Refresh active route vehicles, followed vehicle camera, & termini counts when live vehicles update
        repository.liveVehicles
            .onEach { vehicles ->
                val currentVehicle = _selectedVehicle.value
                if (currentVehicle != null) {
                    vehicles.find { it.vehicleId == currentVehicle.vehicleId }?.let { updated ->
                        _selectedVehicle.value = updated
                        if (_isFollowingVehicle.value) {
                            _cameraFocusEvent.tryEmit(
                                CameraFocusTarget.Point(updated.lat, updated.lng, zoom = 15.6)
                            )
                        }
                    }
                }
                val currentRoute = _selectedRouteDetail.value
                if (currentRoute != null) {
                    val liveOnRoute = vehicles.filter {
                        it.routeId == currentRoute.route.routeId ||
                            it.routeShortName.equals(currentRoute.route.shortName, ignoreCase = true)
                    }
                    _selectedRouteDetail.value = currentRoute.copy(
                        route = currentRoute.route.copy(activeBusCount = liveOnRoute.size),
                        activeVehicles = liveOnRoute
                    )
                }
                if (gtfsSyncState.value is GtfsSyncState.Ready) {
                    _routeList.value = repository.searchRoutes(_searchQuery.value, _selectedCategory.value)
                    refreshGroupedRoutesCounts(vehicles)
                    if (_activeTab.value == ExplorerTab.TERMINI) {
                        _terminiSummaries.value = repository.getTerminiSummaries()
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun refreshGroupedRoutesCounts(vehicles: List<LiveVehicle>) {
        val currentGroups = _groupedRouteNumbers.value
        if (currentGroups.isEmpty()) return
        val countsByRouteId = HashMap<String, Int>()
        for (v in vehicles) {
            if (v.routeId.isNotEmpty()) {
                countsByRouteId[v.routeId] = (countsByRouteId[v.routeId] ?: 0) + 1
            }
        }
        _groupedRouteNumbers.value = currentGroups.mapValues { (_, list) ->
            list.map { route ->
                route.copy(activeBusCount = countsByRouteId[route.routeId] ?: 0)
            }
        }
    }

    private fun loadInitialStaticViews() {
        viewModelScope.launch {
            val allRoutes = repository.getAllRoutesWithCounts()
            _routeList.value = repository.searchRoutes(_searchQuery.value, _selectedCategory.value)

            val rawGrouped = allRoutes.groupBy {
                BengaluruTransitReference.routeGroupKey(it.shortName)
            }
            val ordered = LinkedHashMap<String, List<RouteSummary>>()
            BengaluruTransitReference.routeGroupOrder.forEach { key ->
                rawGrouped[key]?.let { list ->
                    if (list.isNotEmpty()) ordered[key] = list
                }
            }
            rawGrouped.forEach { (key, list) ->
                if (!ordered.containsKey(key) && list.isNotEmpty()) {
                    ordered[key] = list
                }
            }
            _groupedRouteNumbers.value = ordered

            val loc = _userLocation.value
            _nearbyStops.value = repository.searchStops(
                query = _searchQuery.value,
                userLat = loc?.lat,
                userLng = loc?.lng,
                nearbyOnly = _stopsViewMode.value == StopsViewMode.NEARBY
            )
            _terminiSummaries.value = repository.getTerminiSummaries()
        }
    }

    /**
     * Called from lifecycle-aware LaunchedEffect (repeatOnLifecycle STARTED).
     */
    suspend fun runLivePolling() {
        repository.startLivePolling().collect {
            // Polling updates StateFlows in TransitRepository
        }
    }

    fun retryGtfsDownload() {
        viewModelScope.launch {
            repository.initializeGtfs(forceRefresh = true)
        }
    }

    fun refreshLiveNow() {
        if (_isRefreshingLive.value) return
        viewModelScope.launch {
            _isRefreshingLive.value = true
            try {
                repository.refreshLiveFeeds()
            } finally {
                _isRefreshingLive.value = false
            }
        }
    }

    fun selectCategory(category: ServiceCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStopsViewMode(mode: StopsViewMode) {
        _stopsViewMode.value = mode
    }

    fun selectTab(tab: ExplorerTab) {
        _activeTab.value = tab
        if (tab == ExplorerTab.NAMMA_METRO) {
            _showMetroOverlay.value = true
        }
        if (tab == ExplorerTab.TERMINI && _terminiSummaries.value.isEmpty() &&
            gtfsSyncState.value is GtfsSyncState.Ready
        ) {
            viewModelScope.launch {
                _terminiSummaries.value = repository.getTerminiSummaries()
            }
        }
    }

    fun toggleMetroOverlay() {
        _showMetroOverlay.value = !_showMetroOverlay.value
    }

    fun selectMetroStatusFilter(filter: MetroOperationalFilter) {
        _metroStatusFilter.value = filter
        if (!_showMetroOverlay.value) {
            _showMetroOverlay.value = true
        }
        // Clear a selected line if it has no stations/segments matching the newly picked status filter
        val currentLine = _selectedMetroLine.value
        if (currentLine != null && !currentLine.matchesFilter(filter)) {
            _selectedMetroLine.value = null
        }
    }

    fun selectMetroLine(line: MetroLineColor?) {
        val next = if (line != null && _selectedMetroLine.value == line) null else line
        _selectedMetroLine.value = next
        if (next != null) {
            _showMetroOverlay.value = true
            val pts = BengaluruTransitReference.metroLinePolylines[next].orEmpty()
            if (pts.size >= 2) {
                _cameraFocusEvent.tryEmit(CameraFocusTarget.Bounds(pts))
            }
        }
    }

    fun resetMetroFilters() {
        _metroStatusFilter.value = MetroOperationalFilter.ALL
        _selectedMetroLine.value = null
    }

    fun toggleFollowVehicle() {
        val next = !_isFollowingVehicle.value
        _isFollowingVehicle.value = next
        if (next) {
            _selectedVehicle.value?.let { v ->
                _cameraFocusEvent.tryEmit(CameraFocusTarget.Point(v.lat, v.lng, zoom = 15.6))
            }
        }
    }

    fun pauseFollowVehicle() {
        if (_isFollowingVehicle.value) {
            _isFollowingVehicle.value = false
        }
    }

    fun onVehicleTapped(vehicleId: String) {
        val vehicle = repository.liveVehicles.value.find { it.vehicleId == vehicleId } ?: return
        if (_selectedVehicle.value?.vehicleId != vehicleId) {
            _isFollowingVehicle.value = false
        }
        _selectedVehicle.value = vehicle
        _selectedStopDetail.value = null
        _cameraFocusEvent.tryEmit(CameraFocusTarget.Point(vehicle.lat, vehicle.lng, zoom = 15.2))
        if (vehicle.routeId.isNotEmpty()) {
            loadRouteGeometry(vehicle.routeId, centerCamera = false)
        }
    }

    fun onRouteSelected(routeId: String) {
        _isFollowingVehicle.value = false
        _selectedVehicle.value = null
        _selectedStopDetail.value = null
        _selectedMetroDetail.value = null
        _selectedTerminus.value = null
        loadRouteGeometry(routeId, centerCamera = true)
    }

    private fun loadRouteGeometry(routeId: String, centerCamera: Boolean) {
        viewModelScope.launch {
            _isDetailLoading.value = true
            try {
                val detail = getRouteDetailUseCase(routeId)
                _selectedRouteDetail.value = detail
                if (centerCamera && detail != null) {
                    val points = detail.directions.flatMap { it.shapePoints }
                    if (points.isNotEmpty()) {
                        _cameraFocusEvent.tryEmit(CameraFocusTarget.Bounds(points))
                    } else if (detail.activeVehicles.isNotEmpty()) {
                        val v = detail.activeVehicles.first()
                        _cameraFocusEvent.tryEmit(CameraFocusTarget.Point(v.lat, v.lng, zoom = 13.5))
                    }
                }
            } finally {
                _isDetailLoading.value = false
            }
        }
    }

    fun onStopSelected(stopId: String, centerCamera: Boolean = true) {
        viewModelScope.launch {
            _isDetailLoading.value = true
            try {
                val detail = getStopArrivalsUseCase(stopId)
                _selectedStopDetail.value = detail
                _isFollowingVehicle.value = false
                _selectedVehicle.value = null
                if (centerCamera && detail != null) {
                    _cameraFocusEvent.tryEmit(
                        CameraFocusTarget.Point(detail.stop.lat, detail.stop.lng, zoom = 15.8)
                    )
                }
            } finally {
                _isDetailLoading.value = false
            }
        }
    }

    fun onMetroStationSelected(station: MetroStation) {
        _showMetroOverlay.value = true
        _cameraFocusEvent.tryEmit(CameraFocusTarget.Point(station.lat, station.lng, zoom = 15.2))
        viewModelScope.launch {
            _isDetailLoading.value = true
            try {
                _selectedMetroDetail.value = repository.getMetroStationDetail(station)
            } finally {
                _isDetailLoading.value = false
            }
        }
    }

    fun onTerminusSelected(terminus: TerminusSummary) {
        _selectedTerminus.value = terminus
        _cameraFocusEvent.tryEmit(
            CameraFocusTarget.Point(terminus.info.lat, terminus.info.lng, zoom = 15.0)
        )
    }

    fun clearActiveSelection() {
        _isFollowingVehicle.value = false
        _selectedVehicle.value = null
        _selectedRouteDetail.value = null
        _selectedStopDetail.value = null
        _selectedMetroDetail.value = null
        _selectedTerminus.value = null
    }

    fun resetAllFiltersAndSelection() {
        _searchQuery.value = ""
        _selectedCategory.value = ServiceCategory.ALL
        _metroStatusFilter.value = MetroOperationalFilter.ALL
        _selectedMetroLine.value = null
        clearActiveSelection()
        recenterOnBengaluru()
    }

    fun clearStopSelection() {
        _selectedStopDetail.value = null
    }

    fun clearMetroSelection() {
        _selectedMetroDetail.value = null
    }

    fun clearTerminusSelection() {
        _selectedTerminus.value = null
    }

    fun resetMapNorth() {
        _cameraFocusEvent.tryEmit(CameraFocusTarget.ResetNorth)
    }

    fun zoomIn() {
        _cameraFocusEvent.tryEmit(CameraFocusTarget.ZoomBy(1.0))
    }

    fun zoomOut() {
        _cameraFocusEvent.tryEmit(CameraFocusTarget.ZoomBy(-1.0))
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _hasLocationPermission.value = granted
        if (granted) {
            fetchCurrentLocation(centerMap = false)
        }
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(centerMap: Boolean = true) {
        if (!_hasLocationPermission.value) return
        val cts = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    val point = LatLngPoint(location.latitude, location.longitude)
                    _userLocation.value = point
                    if (centerMap) {
                        _isFollowingVehicle.value = false
                        _cameraFocusEvent.tryEmit(CameraFocusTarget.Point(point.lat, point.lng, zoom = 15.0))
                    }
                    viewModelScope.launch {
                        if (gtfsSyncState.value is GtfsSyncState.Ready) {
                            _nearbyStops.value = repository.searchStops(
                                query = _searchQuery.value,
                                userLat = point.lat,
                                userLng = point.lng,
                                nearbyOnly = _stopsViewMode.value == StopsViewMode.NEARBY
                            )
                        }
                    }
                } else if (centerMap) {
                    recenterOnBengaluru()
                }
            }
    }

    fun recenterOnBengaluru() {
        _isFollowingVehicle.value = false
        _cameraFocusEvent.tryEmit(
            CameraFocusTarget.Point(
                BengaluruTransitReference.DEFAULT_CENTER_LAT,
                BengaluruTransitReference.DEFAULT_CENTER_LNG,
                BengaluruTransitReference.DEFAULT_ZOOM
            )
        )
    }
}
