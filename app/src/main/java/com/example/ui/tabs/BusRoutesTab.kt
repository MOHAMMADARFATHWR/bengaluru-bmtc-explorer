package com.example.ui.tabs

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.RouteDetail
import com.example.domain.model.RouteSummary
import com.example.domain.model.ServiceCategory
import com.example.ui.components.Bus3DAvatar
import com.example.ui.components.EmptySearchState
import com.example.ui.components.LivePulseDot
import com.example.ui.components.RouteBadgePill
import com.example.ui.components.ServiceCategoryChipRow
import com.example.ui.theme.LivePulseGreen
import com.example.ui.theme.toComposeColor
import java.util.Locale

/**
 * Tab 1: Bus Routes — synced search input + category filter chips + virtualized list of all BMTC
 * routes with 3D avatars, active live bus counts, and full directional detail panel.
 */
@Composable
fun BusRoutesTab(
    routes: List<RouteSummary>,
    searchQuery: String,
    selectedCategory: ServiceCategory,
    selectedRouteDetail: RouteDetail?,
    onSearchQueryChange: (String) -> Unit,
    onCategorySelected: (ServiceCategory) -> Unit,
    onResetFilters: () -> Unit,
    onRouteClick: (String) -> Unit,
    onClearRoute: () -> Unit,
    onStopClick: (String) -> Unit,
    onVehicleClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedRouteDetail != null) {
        RouteDetailPanel(
            detail = selectedRouteDetail,
            onBack = onClearRoute,
            onStopClick = onStopClick,
            onVehicleClick = onVehicleClick,
            modifier = modifier
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Synced Search & Category Filter Row
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Filter routes (e.g., 500D, KIA-7A, Silk Board)…") },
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
                            contentDescription = "Clear route search"
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("routes_tab_search_input")
        )

        ServiceCategoryChipRow(
            selectedCategory = selectedCategory,
            onCategorySelected = onCategorySelected,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Text(
                text = "${routes.size} BMTC Routes",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val totalLiveOnList = remember(routes) { routes.sumOf { it.activeBusCount } }
            if (totalLiveOnList > 0) {
                Text(
                    text = "$totalLiveOnList live buses",
                    style = MaterialTheme.typography.labelMedium,
                    color = LivePulseGreen
                )
            }
        }

        if (routes.isEmpty()) {
            EmptySearchState(
                title = "No matching BMTC routes",
                subtitle = "Try clearing your search query or switching back to All Buses.",
                onResetFilters = onResetFilters
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bus_routes_list")
            ) {
                items(routes, key = { it.routeId }) { route ->
                    RouteListCard(
                        route = route,
                        onClick = { onRouteClick(route.routeId) }
                    )
                }
            }
        }
    }
}

@Composable
fun RouteListCard(
    route: RouteSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val displayOriginDest = remember(route.longName) {
        route.longName
            .replace(" - ", " ↔ ")
            .replace(" to ", " ↔ ", ignoreCase = true)
            .ifBlank { route.category.displayName }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("route_item_${route.routeId}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Bus3DAvatar(
                category = route.category,
                size = 44.dp
            )
            Spacer(Modifier.width(10.dp))
            RouteBadgePill(
                shortName = route.shortName,
                category = route.category
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayOriginDest,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = route.category.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = route.category.toComposeColor()
                )
            }
            Spacer(Modifier.width(8.dp))
            if (route.activeBusCount > 0) {
                Surface(
                    color = LivePulseGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        LivePulseDot(color = LivePulseGreen, size = 6.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${route.activeBusCount} live",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LivePulseGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RouteDetailPanel(
    detail: RouteDetail,
    onBack: () -> Unit,
    onStopClick: (String) -> Unit,
    onVehicleClick: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedDirIdx by remember(detail.route.routeId) { mutableIntStateOf(0) }
    val direction = detail.directions.getOrNull(selectedDirIdx)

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
                    .testTag("route_detail_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to routes"
                )
            }
            Bus3DAvatar(
                category = detail.route.category,
                size = 42.dp
            )
            Spacer(Modifier.width(8.dp))
            RouteBadgePill(
                shortName = detail.route.shortName,
                category = detail.route.category
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = detail.route.longName.ifBlank { detail.route.shortName },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${detail.activeVehicles.size} live buses · ${detail.route.category.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = LivePulseGreen
                )
            }
        }

        if (detail.directions.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                detail.directions.forEachIndexed { idx, dir ->
                    val prefix = if (idx == 0) "Up" else "Down"
                    FilterChip(
                        selected = idx == selectedDirIdx,
                        onClick = { selectedDirIdx = idx },
                        label = {
                            Text(
                                text = "$prefix · ${dir.headsign.ifBlank { "Direction ${idx + 1}" }}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("route_direction_chip_$idx")
                    )
                }
            }
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            if (detail.activeVehicles.isNotEmpty()) {
                item(key = "live_buses_section") {
                    Text(
                        text = "Live Buses on Route (${detail.activeVehicles.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 8.dp)
                    ) {
                        detail.activeVehicles.take(20).forEach { bus ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clickable { onVehicleClick(bus.vehicleId) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Bus3DAvatar(category = bus.category, size = 28.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = bus.label.ifBlank { bus.vehicleId },
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.0f km/h", bus.speedKmh),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LivePulseGreen
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (direction != null && direction.scheduledDepartures.isNotEmpty()) {
                item(key = "departures_section") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Departures: ${direction.scheduledDepartures.take(8).joinToString(" · ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            val stops = direction?.stops.orEmpty()
            if (stops.isNotEmpty()) {
                item(key = "stops_header") {
                    Text(
                        text = "Ordered Stops (${stops.size})",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 2.dp, bottom = 2.dp)
                    )
                }
            }

            items(stops, key = { "${it.stopId}_${it.sequence}" }) { stop ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { onStopClick(stop.stopId) }
                        .padding(vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(detail.route.category.toComposeColor().copy(alpha = 0.14f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = detail.route.category.toComposeColor(),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stop.stopName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "#${stop.sequence}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
