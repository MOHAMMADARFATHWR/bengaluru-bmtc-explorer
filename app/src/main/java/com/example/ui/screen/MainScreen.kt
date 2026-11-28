package com.example.ui.screen

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Subway
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.domain.model.ExplorerTab
import com.example.domain.model.GtfsSyncState
import com.example.ui.components.FloatingSearchAndFilters
import com.example.ui.components.GtfsLoadingOverlay
import com.example.ui.components.LocationRationaleDialog
import com.example.ui.components.MetroOverlayFilterBar
import com.example.ui.components.OfflineWarningBanner
import com.example.ui.components.SelectedVehicleCard
import com.example.ui.map.BmtcMapCanvas
import com.example.ui.tabs.BusRoutesTab
import com.example.ui.tabs.BusStopsTab
import com.example.ui.tabs.DashboardTab
import com.example.ui.tabs.NammaMetroTab
import com.example.ui.tabs.RouteNumbersTab
import com.example.ui.tabs.TerminiTab
import com.example.ui.theme.MetroPurple
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.StopsViewMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class SheetDetentMode { HALF, FULL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val gtfsSyncState by viewModel.gtfsSyncState.collectAsStateWithLifecycle()
    val feedStatus by viewModel.feedStatus.collectAsStateWithLifecycle()
    val mapBaseVehicles by viewModel.mapBaseVehicles.collectAsStateWithLifecycle()
    val filteredVehicles by viewModel.filteredVehicles.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val stopsViewMode by viewModel.stopsViewMode.collectAsStateWithLifecycle()
    val selectedVehicle by viewModel.selectedVehicle.collectAsStateWithLifecycle()
    val isFollowingVehicle by viewModel.isFollowingVehicle.collectAsStateWithLifecycle()
    val selectedRouteDetail by viewModel.selectedRouteDetail.collectAsStateWithLifecycle()
    val selectedStopDetail by viewModel.selectedStopDetail.collectAsStateWithLifecycle()
    val selectedMetroDetail by viewModel.selectedMetroDetail.collectAsStateWithLifecycle()
    val showMetroOverlay by viewModel.showMetroOverlay.collectAsStateWithLifecycle()
    val metroStatusFilter by viewModel.metroStatusFilter.collectAsStateWithLifecycle()
    val selectedMetroLine by viewModel.selectedMetroLine.collectAsStateWithLifecycle()
    val selectedTerminus by viewModel.selectedTerminus.collectAsStateWithLifecycle()
    val routeList by viewModel.routeList.collectAsStateWithLifecycle()
    val groupedRouteNumbers by viewModel.groupedRouteNumbers.collectAsStateWithLifecycle()
    val nearbyStops by viewModel.nearbyStops.collectAsStateWithLifecycle()
    val autocompleteRoutes by viewModel.autocompleteRoutes.collectAsStateWithLifecycle()
    val autocompleteStops by viewModel.autocompleteStops.collectAsStateWithLifecycle()
    val terminiSummaries by viewModel.terminiSummaries.collectAsStateWithLifecycle()
    val fleetAnalytics by viewModel.fleetAnalytics.collectAsStateWithLifecycle()
    val userLocation by viewModel.userLocation.collectAsStateWithLifecycle()
    val hasLocationPermission by viewModel.hasLocationPermission.collectAsStateWithLifecycle()
    val isDetailLoading by viewModel.isDetailLoading.collectAsStateWithLifecycle()
    val isRefreshingLive by viewModel.isRefreshingLive.collectAsStateWithLifecycle()

    var showLocationRationale by remember { mutableStateOf(false) }
    var deniedLocationOnce by remember { mutableStateOf(false) }
    var sheetDetentMode by remember { mutableStateOf(SheetDetentMode.HALF) }
    var predictiveBackProgress by remember { mutableFloatStateOf(0f) }

    // Lifecycle-aware live GTFS-RT polling (auto-pauses when app is backgrounded)
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.runLivePolling()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(granted)
        if (granted) {
            deniedLocationOnce = false
            viewModel.fetchCurrentLocation(centerMap = true)
        } else {
            deniedLocationOnce = true
            showLocationRationale = true
        }
    }

    // Check existing location permission on launch
    LaunchedEffect(Unit) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onLocationPermissionResult(fineGranted || coarseGranted)
    }

    val launchLocationPrompt: () -> Unit = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val requestLocation: () -> Unit = {
        if (hasLocationPermission) {
            viewModel.fetchCurrentLocation(centerMap = true)
        } else {
            val shouldShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    it,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            } == true
            if (deniedLocationOnce || shouldShowRationale) {
                showLocationRationale = true
            } else {
                launchLocationPrompt()
            }
        }
    }

    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)

    val hasActiveDetail = selectedVehicle != null ||
        selectedRouteDetail != null ||
        selectedStopDetail != null ||
        selectedMetroDetail != null ||
        selectedTerminus != null

    val handleBackEnabled = hasActiveDetail ||
        sheetState.currentValue == SheetValue.Expanded ||
        searchQuery.isNotEmpty()

    PredictiveBackHandler(enabled = handleBackEnabled) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                predictiveBackProgress = backEvent.progress
            }
            predictiveBackProgress = 0f
            when {
                selectedVehicle != null -> viewModel.clearActiveSelection()
                selectedStopDetail != null -> viewModel.clearStopSelection()
                selectedMetroDetail != null -> viewModel.clearMetroSelection()
                selectedTerminus != null -> viewModel.clearTerminusSelection()
                selectedRouteDetail != null -> viewModel.clearActiveSelection()
                sheetState.currentValue == SheetValue.Expanded -> sheetState.partialExpand()
                searchQuery.isNotEmpty() -> viewModel.updateSearchQuery("")
            }
        } catch (e: CancellationException) {
            predictiveBackProgress = 0f
            throw e
        }
    }

    val highlightedStops = when {
        selectedMetroDetail != null -> selectedMetroDetail!!.nearbyStops
        selectedStopDetail != null -> listOf(selectedStopDetail!!.stop)
        else -> emptyList()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideViewport = maxWidth >= 600.dp
        val halfSheetHeight = (maxHeight * 0.54f).coerceIn(360.dp, 540.dp)
        val fullSheetHeight = (maxHeight - 56.dp).coerceAtLeast(halfSheetHeight)
        val targetSheetHeight = if (sheetDetentMode == SheetDetentMode.FULL) fullSheetHeight else halfSheetHeight

        BottomSheetScaffold(
            scaffoldState = scaffoldState,
            sheetPeekHeight = 142.dp,
            sheetMaxWidth = if (isWideViewport) 580.dp else BottomSheetDefaults.SheetMaxWidth,
            sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            sheetContainerColor = MaterialTheme.colorScheme.surface,
            sheetTonalElevation = 4.dp,
            sheetShadowElevation = 14.dp,
            sheetDragHandle = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                    ) {}
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = activeTab.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val isExpanded = sheetState.currentValue == SheetValue.Expanded
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                onClick = {
                                    scope.launch {
                                        if (isExpanded) {
                                            sheetState.partialExpand()
                                        } else {
                                            sheetDetentMode = SheetDetentMode.HALF
                                            sheetState.expand()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("sheet_detent_half_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown
                                        else Icons.Default.KeyboardArrowUp,
                                        contentDescription = if (isExpanded) "Collapse sheet" else "Half expand sheet",
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isExpanded) "Peek" else "Half",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isExpanded && sheetDetentMode == SheetDetentMode.FULL)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                contentColor = if (isExpanded && sheetDetentMode == SheetDetentMode.FULL)
                                    MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface,
                                onClick = {
                                    scope.launch {
                                        if (isExpanded && sheetDetentMode == SheetDetentMode.FULL) {
                                            sheetDetentMode = SheetDetentMode.HALF
                                        } else {
                                            sheetDetentMode = SheetDetentMode.FULL
                                            sheetState.expand()
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("sheet_detent_full_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.OpenInFull,
                                        contentDescription = "Full screen sheet",
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Full",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            },
            sheetContent = {
                val sheetScale = if (selectedVehicle == null && predictiveBackProgress > 0f) {
                    1f - (predictiveBackProgress * 0.04f)
                } else 1f
                val sheetShiftY = if (selectedVehicle == null && predictiveBackProgress > 0f) {
                    predictiveBackProgress * 40f
                } else 0f

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(targetSheetHeight)
                        .navigationBarsPadding()
                        .imePadding()
                        .graphicsLayer {
                            scaleX = sheetScale
                            scaleY = sheetScale
                            translationY = sheetShiftY
                        }
                ) {
                    if (isDetailLoading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                        )
                    }

                    // Exact 6-Tab Navigation Strip matching https://maps.reclaim.city/bmtc/
                    ScrollableTabRow(
                        selectedTabIndex = activeTab.ordinal,
                        edgePadding = 12.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        divider = {},
                        modifier = Modifier.testTag("explorer_tab_row")
                    ) {
                        ExplorerTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                ExplorerTab.BUS_ROUTES -> Icons.Default.DirectionsBus
                                ExplorerTab.ROUTE_NUMBERS -> Icons.Default.GridView
                                ExplorerTab.BUS_STOPS -> Icons.Default.LocationOn
                                ExplorerTab.NAMMA_METRO -> Icons.Default.Subway
                                ExplorerTab.TERMINI -> Icons.Default.Hub
                                ExplorerTab.DASHBOARD -> Icons.Default.Analytics
                            }
                            Tab(
                                selected = activeTab == tab,
                                onClick = {
                                    viewModel.selectTab(tab)
                                    scope.launch {
                                        if (sheetState.currentValue == SheetValue.PartiallyExpanded) {
                                            sheetState.expand()
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.title,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                text = {
                                    Text(
                                        text = tab.title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("tab_${tab.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val enter = fadeIn(tween(180)) + slideInHorizontally(
                                animationSpec = tween(220),
                                initialOffsetX = { if (forward) it / 8 else -it / 8 }
                            )
                            val exit = fadeOut(tween(130)) + slideOutHorizontally(
                                animationSpec = tween(160),
                                targetOffsetX = { if (forward) -it / 10 else it / 10 }
                            )
                            enter togetherWith exit
                        },
                        label = "bottom_sheet_tab_content",
                        modifier = Modifier.weight(1f)
                    ) { currentTab ->
                        when (currentTab) {
                            ExplorerTab.BUS_ROUTES -> BusRoutesTab(
                                routes = routeList,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                selectedRouteDetail = selectedRouteDetail,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onCategorySelected = viewModel::selectCategory,
                                onResetFilters = viewModel::resetAllFiltersAndSelection,
                                onRouteClick = { routeId ->
                                    viewModel.onRouteSelected(routeId)
                                    scope.launch { sheetState.partialExpand() }
                                },
                                onClearRoute = viewModel::clearActiveSelection,
                                onStopClick = { stopId ->
                                    viewModel.onStopSelected(stopId)
                                    viewModel.selectTab(ExplorerTab.BUS_STOPS)
                                },
                                onVehicleClick = { vehicleId ->
                                    viewModel.onVehicleTapped(vehicleId)
                                    scope.launch { sheetState.partialExpand() }
                                }
                            )

                            ExplorerTab.ROUTE_NUMBERS -> RouteNumbersTab(
                                groupedRoutes = groupedRouteNumbers,
                                selectedRouteDetail = selectedRouteDetail,
                                onRouteClick = viewModel::onRouteSelected,
                                onClearRoute = viewModel::clearActiveSelection,
                                onStopClick = { stopId ->
                                    viewModel.onStopSelected(stopId)
                                    viewModel.selectTab(ExplorerTab.BUS_STOPS)
                                },
                                onVehicleClick = { vehicleId ->
                                    viewModel.onVehicleTapped(vehicleId)
                                    scope.launch { sheetState.partialExpand() }
                                },
                                onResetFilters = viewModel::resetAllFiltersAndSelection
                            )

                            ExplorerTab.BUS_STOPS -> BusStopsTab(
                                stops = nearbyStops,
                                searchQuery = searchQuery,
                                stopsViewMode = stopsViewMode,
                                selectedStopDetail = selectedStopDetail,
                                hasLocationPermission = hasLocationPermission,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onStopsViewModeChange = viewModel::setStopsViewMode,
                                onRequestLocationPermission = requestLocation,
                                onResetFilters = viewModel::resetAllFiltersAndSelection,
                                onStopClick = { stopId -> viewModel.onStopSelected(stopId) },
                                onClearStop = viewModel::clearStopSelection,
                                onRouteClick = { routeId ->
                                    viewModel.onRouteSelected(routeId)
                                    viewModel.selectTab(ExplorerTab.BUS_ROUTES)
                                    scope.launch { sheetState.partialExpand() }
                                }
                            )

                            ExplorerTab.NAMMA_METRO -> NammaMetroTab(
                                showMetroOverlay = showMetroOverlay,
                                metroStatusFilter = metroStatusFilter,
                                selectedMetroLine = selectedMetroLine,
                                selectedMetroDetail = selectedMetroDetail,
                                onToggleMetroOverlay = viewModel::toggleMetroOverlay,
                                onStatusFilterSelected = viewModel::selectMetroStatusFilter,
                                onLineSelected = viewModel::selectMetroLine,
                                onResetMetroFilters = viewModel::resetMetroFilters,
                                onStationClick = viewModel::onMetroStationSelected,
                                onClearStation = viewModel::clearMetroSelection,
                                onStopClick = { stopId ->
                                    viewModel.onStopSelected(stopId)
                                    viewModel.selectTab(ExplorerTab.BUS_STOPS)
                                },
                                onRouteClick = { routeId ->
                                    viewModel.onRouteSelected(routeId)
                                    viewModel.selectTab(ExplorerTab.BUS_ROUTES)
                                    scope.launch { sheetState.partialExpand() }
                                }
                            )

                            ExplorerTab.TERMINI -> TerminiTab(
                                termini = terminiSummaries,
                                selectedTerminus = selectedTerminus,
                                onTerminusClick = viewModel::onTerminusSelected,
                                onClearTerminus = viewModel::clearTerminusSelection,
                                onRouteClick = { routeId ->
                                    viewModel.onRouteSelected(routeId)
                                    viewModel.selectTab(ExplorerTab.BUS_ROUTES)
                                    scope.launch { sheetState.partialExpand() }
                                },
                                onVehicleClick = { vehicleId ->
                                    viewModel.onVehicleTapped(vehicleId)
                                    scope.launch { sheetState.partialExpand() }
                                }
                            )

                            ExplorerTab.DASHBOARD -> DashboardTab(
                                analytics = fleetAnalytics,
                                isRefreshing = isRefreshingLive,
                                onRefreshLive = viewModel::refreshLiveNow,
                                onResyncGtfs = viewModel::retryGtfsDownload,
                                onRouteClick = { routeId ->
                                    viewModel.onRouteSelected(routeId)
                                    viewModel.selectTab(ExplorerTab.BUS_ROUTES)
                                    scope.launch { sheetState.partialExpand() }
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding())
            ) {
                // Full-screen interactive MapLibre live map
                BmtcMapCanvas(
                    vehicles = mapBaseVehicles,
                    selectedCategory = selectedCategory,
                    selectedVehicle = selectedVehicle,
                    selectedRouteDetail = selectedRouteDetail,
                    highlightedStops = highlightedStops,
                    showMetroOverlay = showMetroOverlay,
                    metroStatusFilter = metroStatusFilter,
                    selectedMetroLine = selectedMetroLine,
                    userLocation = userLocation,
                    cameraFocusEvent = viewModel.cameraFocusEvent,
                    onVehicleClick = { vehicleId ->
                        viewModel.onVehicleTapped(vehicleId)
                    },
                    onStopClick = { stopId ->
                        viewModel.onStopSelected(stopId)
                        viewModel.selectTab(ExplorerTab.BUS_STOPS)
                        scope.launch { sheetState.expand() }
                    },
                    onMetroStationClick = { station ->
                        viewModel.onMetroStationSelected(station)
                        viewModel.selectTab(ExplorerTab.NAMMA_METRO)
                        scope.launch { sheetState.expand() }
                    },
                    onUserPanMap = viewModel::pauseFollowVehicle,
                    modifier = Modifier.fillMaxSize()
                )

                // Top floating search bar, category chips, offline banner, and active route pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    FloatingSearchAndFilters(
                        searchQuery = searchQuery,
                        onQueryChange = viewModel::updateSearchQuery,
                        selectedCategory = selectedCategory,
                        onCategorySelected = viewModel::selectCategory,
                        autocompleteRoutes = autocompleteRoutes,
                        autocompleteStops = autocompleteStops,
                        hasActiveSelection = hasActiveDetail,
                        onSelectRouteSuggestion = { routeId ->
                            viewModel.onRouteSelected(routeId)
                            scope.launch { sheetState.partialExpand() }
                        },
                        onSelectStopSuggestion = { stopId ->
                            viewModel.onStopSelected(stopId)
                            viewModel.selectTab(ExplorerTab.BUS_STOPS)
                            scope.launch { sheetState.expand() }
                        },
                        onResetAll = viewModel::resetAllFiltersAndSelection,
                        activeVehicleCount = filteredVehicles.size,
                        feedStatus = feedStatus
                    )

                    AnimatedVisibility(
                        visible = showMetroOverlay,
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(140)) + shrinkVertically()
                    ) {
                        MetroOverlayFilterBar(
                            statusFilter = metroStatusFilter,
                            selectedLine = selectedMetroLine,
                            onStatusFilterSelected = viewModel::selectMetroStatusFilter,
                            onLineSelected = viewModel::selectMetroLine
                        )
                    }

                    AnimatedVisibility(visible = gtfsSyncState is GtfsSyncState.Ready && feedStatus.isOffline) {
                        OfflineWarningBanner(
                            onRetry = viewModel::refreshLiveNow,
                            modifier = Modifier.widthIn(max = 580.dp)
                        )
                    }

                    AnimatedVisibility(
                        visible = selectedRouteDetail != null,
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(140)) + shrinkVertically()
                    ) {
                        selectedRouteDetail?.let { detail ->
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(999.dp),
                                shadowElevation = 4.dp,
                                onClick = viewModel::clearActiveSelection,
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .padding(horizontal = 16.dp)
                                    .testTag("clear_route_filter_pill")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "Route ${detail.route.shortName} · ${detail.activeVehicles.size} live",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear route filter",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Right-aligned Zoom In / Zoom Out pill control
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    contentColor = MaterialTheme.colorScheme.primary,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(
                            onClick = viewModel::zoomIn,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Zoom in map"
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.width(28.dp),
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                        IconButton(
                            onClick = viewModel::zoomOut,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = "Zoom out map"
                            )
                        }
                    }
                }

                // Right-aligned vertical stack of Map Utility FABs above bottom sheet / telemetry card
                val fabBottomPadding by animateDpAsState(
                    targetValue = if (selectedVehicle != null) 224.dp else 16.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "fab_bottom_padding"
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = fabBottomPadding)
                ) {
                    SmallFloatingActionButton(
                        onClick = viewModel::toggleMetroOverlay,
                        shape = CircleShape,
                        containerColor = if (showMetroOverlay) MetroPurple else MaterialTheme.colorScheme.surface,
                        contentColor = if (showMetroOverlay) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_metro_toggle_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Subway,
                            contentDescription = "Toggle Namma Metro overlay"
                        )
                    }
                    SmallFloatingActionButton(
                        onClick = viewModel::resetMapNorth,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_reset_north_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Explore,
                            contentDescription = "Reset map north and bearing"
                        )
                    }
                    SmallFloatingActionButton(
                        onClick = requestLocation,
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_my_location_fab")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Recenter on my location"
                        )
                    }
                }

                // Tapped Bus Telemetry Card floating cleanly above the BottomSheet peek
                AnimatedVisibility(
                    visible = selectedVehicle != null,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 480.dp)
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .graphicsLayer {
                            if (selectedVehicle != null && predictiveBackProgress > 0f) {
                                val s = 1f - (predictiveBackProgress * 0.08f)
                                scaleX = s
                                scaleY = s
                                translationY = predictiveBackProgress * 80f
                            }
                        }
                ) {
                    selectedVehicle?.let { bus ->
                        SelectedVehicleCard(
                            vehicle = bus,
                            routeDetail = selectedRouteDetail,
                            isFollowing = isFollowingVehicle,
                            onToggleFollow = viewModel::toggleFollowVehicle,
                            onClose = viewModel::clearActiveSelection,
                            onInspectRoute = { routeId ->
                                viewModel.onRouteSelected(routeId)
                                viewModel.selectTab(ExplorerTab.BUS_ROUTES)
                                scope.launch { sheetState.expand() }
                            }
                        )
                    }
                }
            }
        }

        // First-launch GTFS onboarding & progress overlay
        if (gtfsSyncState !is GtfsSyncState.Ready) {
            GtfsLoadingOverlay(
                syncState = gtfsSyncState,
                onRetry = viewModel::retryGtfsDownload
            )
        }

        // Runtime Location Permission Rationale Dialog with manual browse fallback
        if (showLocationRationale) {
            LocationRationaleDialog(
                onConfirm = {
                    showLocationRationale = false
                    launchLocationPrompt()
                },
                onBrowseManually = {
                    showLocationRationale = false
                    viewModel.setStopsViewMode(StopsViewMode.ALL)
                    viewModel.selectTab(ExplorerTab.BUS_STOPS)
                    scope.launch { sheetState.expand() }
                },
                onDismiss = {
                    showLocationRationale = false
                }
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
