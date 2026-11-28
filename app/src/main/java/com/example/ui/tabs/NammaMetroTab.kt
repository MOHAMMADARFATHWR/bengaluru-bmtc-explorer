package com.example.ui.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.example.domain.model.MetroStation
import com.example.domain.model.MetroStationDetail
import com.example.domain.model.RouteSummary
import com.example.ui.components.LivePulseDot
import com.example.ui.components.Metro3DAvatar
import com.example.ui.components.RouteBadgePill
import com.example.ui.theme.LivePulseGreen
import com.example.ui.theme.toComposeColor

/**
 * Tab 4: Namma Metro — Purple, Green, and Yellow lines + interchange stations directory.
 * Tapping a station toggles the Metro map overlay, highlights feeder bus stops within 500m,
 * and lists connecting MF and trunk BMTC routes with live bus counts.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NammaMetroTab(
    showMetroOverlay: Boolean,
    selectedMetroDetail: MetroStationDetail?,
    onToggleMetroOverlay: () -> Unit,
    onStationClick: (MetroStation) -> Unit,
    onClearStation: () -> Unit,
    onStopClick: (String) -> Unit,
    onRouteClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedMetroDetail != null) {
        Column(modifier = modifier.fillMaxSize()) {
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
                    line = selectedMetroDetail.station.line,
                    size = 44.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedMetroDetail.station.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${selectedMetroDetail.station.line.lineName} · Feeder Stops & Live Routes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedMetroDetail.feederRoutes.isNotEmpty()) {
                    item(key = "mf_routes_hdr") {
                        Text(
                            text = "Metro Feeder (MF) Routes (${selectedMetroDetail.feederRoutes.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedMetroDetail.feederRoutes.forEach { route ->
                                MetroRouteChipWithCount(
                                    route = route,
                                    onClick = { onRouteClick(route.routeId) }
                                )
                            }
                        }
                    }
                }

                if (selectedMetroDetail.trunkRoutes.isNotEmpty()) {
                    item(key = "trunk_routes_hdr") {
                        Text(
                            text = "Connecting Trunk BMTC Routes (${selectedMetroDetail.trunkRoutes.size})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedMetroDetail.trunkRoutes.take(36).forEach { route ->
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
                        text = "Nearby Bus Stops within 500m (${selectedMetroDetail.nearbyStops.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                items(selectedMetroDetail.nearbyStops, key = { it.stopId }) { stop ->
                    StopCard(stop = stop, onClick = { onStopClick(stop.stopId) })
                }
            }
        }
        return
    }

    var selectedLine by remember { mutableStateOf<MetroLineColor?>(null) }
    var interchangeOnly by remember { mutableStateOf(false) }
    val stations = remember(selectedLine, interchangeOnly) {
        BengaluruTransitReference.metroStations.filter { st ->
            (selectedLine == null || st.line == selectedLine) &&
                (!interchangeOnly || st.isInterchange)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Subway,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Show Metro Overlay on Map",
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Switch(
                checked = showMetroOverlay,
                onCheckedChange = { onToggleMetroOverlay() },
                modifier = Modifier.testTag("metro_overlay_switch")
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            FilterChip(
                selected = selectedLine == null && !interchangeOnly,
                onClick = {
                    selectedLine = null
                    interchangeOnly = false
                },
                label = { Text("All Lines") },
                modifier = Modifier.minimumInteractiveComponentSize()
            )
            MetroLineColor.entries.forEach { line ->
                val lineColor = line.toComposeColor()
                FilterChip(
                    selected = selectedLine == line,
                    onClick = { selectedLine = if (selectedLine == line) null else line },
                    label = { Text(line.lineName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = lineColor,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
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
                            .heightIn(min = 58.dp)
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
                            Text(
                                text = station.line.lineName +
                                    if (station.isInterchange) " · Interchange" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = lineColor
                            )
                        }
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

@Composable
private fun MetroRouteChipWithCount(
    route: RouteSummary,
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
                category = route.category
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
