package com.example.ui.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.domain.model.RouteDetail
import com.example.domain.model.RouteSummary
import com.example.ui.components.EmptySearchState
import com.example.ui.theme.LivePulseGreen
import com.example.ui.theme.toComposeColor

/**
 * Tab 2: Route Numbers — fast virtualized LazyVerticalGrid grouped by BMTC series
 * (KIA, 500-Series, V-Series, MF-Series, G-Series, 300-Series, 200-Series, Other).
 * Tapping any route number opens the directional detail view with live buses + ordered stops.
 */
@Composable
fun RouteNumbersTab(
    groupedRoutes: Map<String, List<RouteSummary>>,
    selectedRouteDetail: RouteDetail?,
    onRouteClick: (String) -> Unit,
    onClearRoute: () -> Unit,
    onStopClick: (String) -> Unit,
    onVehicleClick: (String) -> Unit,
    onResetFilters: () -> Unit,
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

    val groupKeys = remember(groupedRoutes) { groupedRoutes.keys.toList() }
    var activeGroup by remember(groupKeys) { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        if (groupKeys.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "all_groups") {
                    FilterChip(
                        selected = activeGroup == null,
                        onClick = { activeGroup = null },
                        label = { Text("All Series") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
                items(groupKeys, key = { it }) { key ->
                    FilterChip(
                        selected = activeGroup == key,
                        onClick = { activeGroup = if (activeGroup == key) null else key },
                        label = { Text(key) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        val visibleEntries = remember(groupedRoutes, activeGroup) {
            if (activeGroup == null) groupedRoutes.entries.toList()
            else groupedRoutes.entries.filter { it.key == activeGroup }
        }

        if (visibleEntries.isEmpty()) {
            EmptySearchState(
                title = "No route numbers available",
                subtitle = "Route series index will appear once GTFS schedule sync completes.",
                onResetFilters = {
                    activeGroup = null
                    onResetFilters()
                }
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 96.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("route_numbers_grid")
            ) {
                visibleEntries.forEach { (groupName, routes) ->
                    item(
                        key = "hdr_$groupName",
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 2.dp)
                        ) {
                            Text(
                                text = groupName,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${routes.size} routes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(
                        items = routes,
                        key = { "rn_${groupName}_${it.routeId}" }
                    ) { route ->
                        val bg = route.category.toComposeColor()
                        val isLive = route.activeBusCount > 0
                        Surface(
                            color = bg.copy(alpha = if (isLive) 1f else 0.14f),
                            contentColor = if (isLive) Color.White else bg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onRouteClick(route.routeId) }
                                .testTag("route_number_chip_${route.routeId}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = route.shortName,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isLive) {
                                    Spacer(Modifier.width(4.dp))
                                    Surface(
                                        color = LivePulseGreen,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "${route.activeBusCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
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
}
