package com.example.ui.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.StopArrival
import com.example.domain.model.StopDetail
import com.example.domain.model.StopSummary
import com.example.ui.components.EmptySearchState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.RouteBadgePill
import com.example.ui.theme.DelayOrange
import com.example.ui.theme.LivePulseGreen
import com.example.ui.viewmodel.StopsViewMode

/**
 * Tab 3: Bus Stops — Nearby GPS-sorted stops vs All Stops instant search + live/scheduled Arrival Board.
 */
@Composable
fun BusStopsTab(
    stops: List<StopSummary>,
    searchQuery: String,
    stopsViewMode: StopsViewMode,
    selectedStopDetail: StopDetail?,
    hasLocationPermission: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onStopsViewModeChange: (StopsViewMode) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onResetFilters: () -> Unit,
    onStopClick: (String) -> Unit,
    onClearStop: () -> Unit,
    onRouteClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedStopDetail != null) {
        StopArrivalBoardPanel(
            detail = selectedStopDetail,
            onBack = onClearStop,
            onRouteClick = onRouteClick,
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Instant Stop Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search stops (e.g., Majestic, Silk Board, Indiranagar)…") },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear stop search"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("stops_tab_search_input")
        )

        // Nearby Stops vs All Stops Toggle Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            StopsViewMode.entries.forEach { mode ->
                FilterChip(
                    selected = stopsViewMode == mode,
                    onClick = { onStopsViewModeChange(mode) },
                    label = { Text(mode.label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stops_mode_${mode.name.lowercase()}")
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "${stops.size} stops",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!hasLocationPermission && stopsViewMode == StopsViewMode.NEARBY) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Nearby stops need location access",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Showing stops near Majestic. Enable GPS to sort by your distance.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onRequestLocationPermission,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("enable_location_button")
                    ) {
                        Text(stringResource(R.string.enable_location))
                    }
                }
            }
        }

        if (stops.isEmpty()) {
            EmptySearchState(
                title = "No matching bus stops found",
                subtitle = "Try searching another stop name or resetting your filters.",
                onResetFilters = onResetFilters
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bus_stops_list")
            ) {
                items(stops, key = { it.stopId }) { stop ->
                    StopCard(
                        stop = stop,
                        onClick = { onStopClick(stop.stopId) }
                    )
                }
            }
        }
    }
}

@Composable
fun StopCard(
    stop: StopSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("stop_item_${stop.stopId}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stop.stopName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (stop.stopCode.isNotBlank()) "Stop Code: ${stop.stopCode}" else "Stop ID: ${stop.stopId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (stop.distanceMeters != null) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = BengaluruTransitReference.formatDistance(stop.distanceMeters),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StopArrivalBoardPanel(
    detail: StopDetail,
    onBack: () -> Unit,
    onRouteClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("stop_board_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to stops"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = detail.stop.stopName,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${detail.servingRoutes.size} serving routes · Live & Scheduled Arrival Board",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (detail.servingRoutes.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                detail.servingRoutes.forEach { route ->
                    RouteBadgePill(
                        shortName = route.shortName,
                        category = route.category,
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clickable { onRouteClick(route.routeId) }
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        if (detail.arrivals.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Text(
                    text = "No upcoming arrivals in the next 2 hours. Tap any route badge above to view live buses.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("stop_arrival_board_list")
            ) {
                items(detail.arrivals, key = { "${it.tripId}_${it.isLive}_${it.scheduledTimeFormatted}" }) { arrival ->
                    ArrivalRowCard(
                        arrival = arrival,
                        onClick = { onRouteClick(arrival.routeId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArrivalRowCard(
    arrival: StopArrival,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (arrival.isLive) LivePulseGreen.copy(alpha = 0.08f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            RouteBadgePill(
                shortName = arrival.routeShortName,
                category = arrival.category
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = arrival.headsign.ifBlank { arrival.routeLongName },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (arrival.isLive) {
                        LivePulseDot(color = LivePulseGreen, size = 7.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "LIVE ETA${arrival.vehicleId?.let { " · $it" } ?: ""}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LivePulseGreen
                        )
                    } else {
                        Text(
                            text = "Scheduled · ${arrival.scheduledTimeFormatted}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                val etaText = when {
                    arrival.etaMinutes == null -> arrival.scheduledTimeFormatted
                    arrival.etaMinutes <= 0 -> "Due"
                    arrival.etaMinutes < 60 -> "${arrival.etaMinutes} min"
                    else -> arrival.scheduledTimeFormatted
                }
                Text(
                    text = etaText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (arrival.isLive) LivePulseGreen else MaterialTheme.colorScheme.onSurface
                )
                if (arrival.delaySeconds != null && arrival.delaySeconds > 120) {
                    Text(
                        text = "+${arrival.delaySeconds / 60}m late",
                        style = MaterialTheme.typography.labelSmall,
                        color = DelayOrange
                    )
                }
            }
        }
    }
}
