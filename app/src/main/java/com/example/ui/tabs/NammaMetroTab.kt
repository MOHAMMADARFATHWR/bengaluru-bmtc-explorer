package com.example.ui.tabs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Subway
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.MetroLineColor
import com.example.domain.model.MetroLineStatus
import com.example.domain.model.MetroOperationalFilter
import com.example.domain.model.MetroStation
import com.example.domain.model.MetroStationDetail
import com.example.domain.model.RouteSummary
import com.example.ui.components.LivePulseDot
import com.example.ui.components.Metro3DAvatar
import com.example.ui.components.RouteBadgePill
import com.example.ui.theme.DelayOrange
import com.example.ui.theme.LivePulseGreen
import com.example.ui.theme.toComposeColor

/**
 * Tab 4: Namma Metro — All Bengaluru Metro lines (Active: Purple, Green, Yellow, Pink elevated;
 * In Progress: Pink underground, Blue Airport/ORR, Orange Phase 3, Red Phase 3A) + interchange directory.
 * Tapping a line or operational status filter updates the distinct MapLibre line layers instantaneously.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NammaMetroTab(
    showMetroOverlay: Boolean,
    metroStatusFilter: MetroOperationalFilter,
    selectedMetroLine: MetroLineColor?,
    selectedMetroDetail: MetroStationDetail?,
    onToggleMetroOverlay: () -> Unit,
    onStatusFilterSelected: (MetroOperationalFilter) -> Unit,
    onLineSelected: (MetroLineColor?) -> Unit,
    onResetMetroFilters: () -> Unit,
    onStationClick: (MetroStation) -> Unit,
    onClearStation: () -> Unit,
    onStopClick: (String) -> Unit,
    onRouteClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = selectedMetroDetail,
        transitionSpec = {
            if (targetState != null) {
                (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { it / 6 }) togetherWith
                    (fadeOut(tween(130)) + slideOutHorizontally(tween(150)) { -it / 8 })
            } else {
                (fadeIn(tween(180)) + slideInHorizontally(tween(220)) { -it / 6 }) togetherWith
                    (fadeOut(tween(130)) + slideOutHorizontally(tween(150)) { it / 8 })
            }
        },
        label = "metro_tab_detail_transition",
        modifier = modifier.fillMaxSize()
    ) { detail ->
    if (detail != null) {
        val station = detail.station
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IconButton(
                    onClick = onClearStation,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Namma Metro stations"
                    )
                }
                Metro3DAvatar(
                    line = station.line,
                    size = 44.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = station.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        StationOperationalBadge(isOperational = station.isOperational)
                    }
                    Text(
                        text = "${station.line.lineName} (${station.line.status.label}) · Feeder Stops & Live Routes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (detail.feederRoutes.isNotEmpty()) {
                    item(key = "mf_routes_hdr") {
                        Text(
                            text = "Metro Feeder (MF) Routes (${detail.feederRoutes.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            detail.feederRoutes.forEach { route ->
                                MetroRouteChipWithCount(
                                    route = route,
                                    stationLine = station.line,
                                    onClick = { onRouteClick(route.routeId) }
                                )
                            }
                        }
                    }
                }

                if (detail.trunkRoutes.isNotEmpty()) {
                    item(key = "trunk_routes_hdr") {
                        Text(
                            text = "Connecting Trunk BMTC Routes (${detail.trunkRoutes.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            detail.trunkRoutes.take(36).forEach { route ->
                                MetroRouteChipWithCount(
                                    route = route,
                                    onClick = { onRouteClick(route.routeId) }
                                )
                            }
                        }
                    }
                }

                item(key = "nearby_feeder_stops_hdr") {
                    Text(
                        text = "Nearby Bus Stops within 500m (${detail.nearbyStops.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                items(detail.nearbyStops, key = { it.stopId }) { stop ->
                    StopCard(stop = stop, onClick = { onStopClick(stop.stopId) })
                }
            }
        }
    } else {
        var interchangeOnly by remember { mutableStateOf(false) }

        val stations = remember(selectedMetroLine, metroStatusFilter, interchangeOnly) {
            BengaluruTransitReference.metroStations.filter { st ->
                val matchesLine = selectedMetroLine == null || st.line == selectedMetroLine
                val matchesStatus = st.matchesFilter(metroStatusFilter)
                val matchesInterchange = !interchangeOnly || st.isInterchange
                matchesLine && matchesStatus && matchesInterchange
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Subway,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Show Metro Overlay on Map",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Solid lines = Active · Dashed lines = In Progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = showMetroOverlay,
                onCheckedChange = { onToggleMetroOverlay() },
                modifier = Modifier.testTag("metro_overlay_switch")
            )
        }

        // Line filter chips (All + Purple, Green, Yellow, Pink, Blue, Orange, Red + Interchanges)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp)
        ) {
            FilterChip(
                selected = selectedMetroLine == null && !interchangeOnly && metroStatusFilter == MetroOperationalFilter.ALL,
                onClick = {
                    onResetMetroFilters()
                    interchangeOnly = false
                },
                label = { Text("All Lines (${MetroLineColor.entries.size})") },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("metro_filter_all_lines")
            )
            MetroLineColor.entries
                .filter { it.matchesFilter(metroStatusFilter) }
                .forEach { line ->
                    val lineColor = line.toComposeColor()
                    val chipSuffix = when (line.status) {
                        MetroLineStatus.ACTIVE -> ""
                        MetroLineStatus.PARTIALLY_ACTIVE -> " · Part Active"
                        MetroLineStatus.UNDER_CONSTRUCTION,
                        MetroLineStatus.PLANNED -> " · In Progress"
                    }
                    FilterChip(
                        selected = selectedMetroLine == line,
                        onClick = { onLineSelected(line) },
                        label = { Text("${line.lineName}$chipSuffix") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = lineColor,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("metro_line_chip_${line.name.lowercase()}")
                    )
                }
            FilterChip(
                selected = interchangeOnly,
                onClick = { interchangeOnly = !interchangeOnly },
                label = { Text("Interchanges") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        modifier = Modifier.height(16.dp)
                    )
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            )
        }

        // Operational status filter chips (synced directly with MapLibre distinct layers)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp)
        ) {
            MetroOperationalFilter.entries.forEach { filter ->
                FilterChip(
                    selected = metroStatusFilter == filter,
                    onClick = { onStatusFilterSelected(filter) },
                    label = { Text(filter.label) },
                    leadingIcon = when (filter) {
                        MetroOperationalFilter.ALL -> null
                        MetroOperationalFilter.ACTIVE -> {
                            {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (metroStatusFilter == filter) Color.White else LivePulseGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        MetroOperationalFilter.IN_PROGRESS -> {
                            {
                                Icon(
                                    imageVector = Icons.Default.Construction,
                                    contentDescription = null,
                                    tint = if (metroStatusFilter == filter) Color.White else DelayOrange,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = when (filter) {
                            MetroOperationalFilter.ACTIVE -> LivePulseGreen
                            MetroOperationalFilter.IN_PROGRESS -> DelayOrange
                            MetroOperationalFilter.ALL -> MaterialTheme.colorScheme.primary
                        },
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("metro_status_chip_${filter.name.lowercase()}")
                )
            }
        }

        // Line status cards carousel or focused line summary banner
        if (selectedMetroLine != null) {
            LineStatusSummaryCard(
                line = selectedMetroLine,
                isSelected = true,
                onClick = { onLineSelected(null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                MetroLineColor.entries
                    .filter { it.matchesFilter(metroStatusFilter) }
                    .forEach { line ->
                        LineStatusSummaryCard(
                            line = line,
                            isSelected = false,
                            onClick = { onLineSelected(line) },
                            modifier = Modifier.widthIn(min = 215.dp, max = 250.dp)
                        )
                    }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("metro_stations_list")
        ) {
            items(stations, key = { it.id }) { station ->
                val lineColor = station.line.toComposeColor()
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStationClick(station) }
                        .testTag("metro_station_${station.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 60.dp)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Metro3DAvatar(
                            line = station.line,
                            size = 44.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = station.line.lineName +
                                        if (station.isInterchange) " · Interchange" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = lineColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                StationOperationalBadge(isOperational = station.isOperational)
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Feeders",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun LineStatusSummaryCard(
    line: MetroLineColor,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lineColor = line.toComposeColor()
    val lineStations = remember(line) {
        BengaluruTransitReference.metroStations.filter { it.line == line }
    }
    val activeCount = remember(lineStations) { lineStations.count { it.isOperational } }
    val inProgressCount = lineStations.size - activeCount

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) {
            lineColor.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        },
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = lineColor.copy(alpha = if (isSelected) 0.7f else 0.35f)
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (line.status.isOperational) {
                    LivePulseDot(color = lineColor, size = 8.dp)
                } else {
                    Surface(
                        shape = CircleShape,
                        color = lineColor,
                        modifier = Modifier.size(9.dp)
                    ) {}
                }
                Text(
                    text = line.lineName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = lineColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                LineStatusBadge(status = line.status)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = line.corridor,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            val countText = when {
                activeCount > 0 && inProgressCount > 0 -> "$activeCount Active · $inProgressCount In Progress"
                activeCount > 0 -> "$activeCount Active Stations"
                else -> "$inProgressCount Stations Planned / Under Construction"
            }
            Text(
                text = countText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LineStatusBadge(status: MetroLineStatus) {
    val badgeColor = when (status) {
        MetroLineStatus.ACTIVE -> LivePulseGreen
        MetroLineStatus.PARTIALLY_ACTIVE -> DelayOrange
        MetroLineStatus.UNDER_CONSTRUCTION -> DelayOrange
        MetroLineStatus.PLANNED -> MaterialTheme.colorScheme.secondary
    }
    val shortText = when (status) {
        MetroLineStatus.ACTIVE -> "Active"
        MetroLineStatus.PARTIALLY_ACTIVE -> "Part Active"
        MetroLineStatus.UNDER_CONSTRUCTION -> "In Progress"
        MetroLineStatus.PLANNED -> "Phase 3A"
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = badgeColor.copy(alpha = 0.16f)
    ) {
        Text(
            text = shortText,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = badgeColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun StationOperationalBadge(isOperational: Boolean) {
    val color = if (isOperational) LivePulseGreen else DelayOrange
    val label = if (isOperational) "Active" else "In Progress"
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.15f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetroRouteChipWithCount(
    route: RouteSummary,
    stationLine: MetroLineColor? = null,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(end = if (route.activeBusCount > 0) 8.dp else 0.dp)
        ) {
            RouteBadgePill(
                shortName = route.shortName,
                category = route.category,
                metroLineColor = stationLine
            )
            if (route.activeBusCount > 0) {
                Spacer(Modifier.width(6.dp))
                LivePulseDot(color = LivePulseGreen, size = 6.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${route.activeBusCount}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LivePulseGreen
                )
            }
        }
    }
}
