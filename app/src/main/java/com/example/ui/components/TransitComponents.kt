package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subway
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.BengaluruTransitReference
import com.example.domain.model.FeedStatus
import com.example.domain.model.GtfsSyncState
import com.example.domain.model.LiveVehicle
import com.example.domain.model.MetroLineColor
import com.example.domain.model.MetroOperationalFilter
import com.example.domain.model.RouteDetail
import com.example.domain.model.RouteSummary
import com.example.domain.model.ServiceCategory
import com.example.domain.model.StopSummary
import com.example.ui.theme.BmtcAmber
import com.example.ui.theme.BmtcCyan
import com.example.ui.theme.BmtcNavy
import com.example.ui.theme.DelayOrange
import com.example.ui.theme.FeederPurple
import com.example.ui.theme.LivePulseGreen
import com.example.ui.theme.MetroPurple
import com.example.ui.theme.toComposeColor
import java.text.NumberFormat
import java.util.Locale

@Composable
fun Bus3DAvatar(
    category: ServiceCategory,
    metroLineColor: MetroLineColor? = null,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val drawableRes = when (category) {
        ServiceCategory.VAJRA_AC -> R.drawable.img_avatar_bus_vajra_1795858294547
        ServiceCategory.VAYU_VAJRA -> R.drawable.img_avatar_bus_vayu_1795858293699
        ServiceCategory.ORDINARY,
        ServiceCategory.METRO_FEEDER,
        ServiceCategory.ALL -> R.drawable.img_avatar_bus_ordinary_1795858292708
    }
    val resolvedLineColor = metroLineColor ?: MetroLineColor.PURPLE
    val ringColor = if (category == ServiceCategory.METRO_FEEDER) FeederPurple else category.toComposeColor()
    val innerTint = if (category == ServiceCategory.METRO_FEEDER) resolvedLineColor.toComposeColor() else ringColor

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(elevation = 4.dp, shape = CircleShape, spotColor = ringColor.copy(alpha = 0.45f))
            .clip(CircleShape)
            .border(width = 2.5.dp, color = ringColor, shape = CircleShape)
            .background(innerTint.copy(alpha = 0.16f))
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = "${category.displayName} 3D bus avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (category == ServiceCategory.METRO_FEEDER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(innerTint.copy(alpha = 0.22f))
            )
        }
    }
}

@Composable
fun Metro3DAvatar(
    line: MetroLineColor? = null,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val ringColor = line?.toComposeColor() ?: MetroPurple
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .shadow(elevation = 4.dp, shape = CircleShape, spotColor = ringColor.copy(alpha = 0.45f))
            .clip(CircleShape)
            .border(width = 2.dp, color = ringColor, shape = CircleShape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_avatar_metro_train_1795858295584),
            contentDescription = "${line?.lineName ?: "Namma Metro"} 3D train avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun RouteBadgePill(
    shortName: String,
    category: ServiceCategory,
    metroLineColor: MetroLineColor? = null,
    modifier: Modifier = Modifier
) {
    val resolvedLineColor = metroLineColor ?: MetroLineColor.PURPLE
    val bgColor = if (category == ServiceCategory.METRO_FEEDER) {
        resolvedLineColor.toComposeColor()
    } else {
        category.toComposeColor()
    }
    val borderColor = if (category == ServiceCategory.METRO_FEEDER) FeederPurple else Color.Transparent

    Surface(
        color = bgColor,
        contentColor = Color.White,
        shape = RoundedCornerShape(8.dp),
        border = if (borderColor != Color.Transparent) androidx.compose.foundation.BorderStroke(2.dp, borderColor) else null,
        modifier = modifier
    ) {
        Text(
            text = shortName,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun LivePulseDot(
    color: Color = LivePulseGreen,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val ringScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 2.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring_scale"
    )
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.68f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring_alpha"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scale(ringScale)
                .alpha(ringAlpha)
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
fun FloatingSearchAndFilters(
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    selectedCategory: ServiceCategory,
    onCategorySelected: (ServiceCategory) -> Unit,
    autocompleteRoutes: List<RouteSummary>,
    autocompleteStops: List<StopSummary>,
    hasActiveSelection: Boolean,
    onSelectRouteSuggestion: (String) -> Unit,
    onSelectStopSuggestion: (String) -> Unit,
    onResetAll: () -> Unit,
    activeVehicleCount: Int,
    feedStatus: FeedStatus,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var isFocused by remember { mutableStateOf(false) }
    val showSuggestions = isFocused && searchQuery.isNotBlank() &&
        (autocompleteRoutes.isNotEmpty() || autocompleteStops.isNotEmpty())
    val animatedCount by animateIntAsState(
        targetValue = activeVehicleCount,
        animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
        label = "animated_live_count"
    )
    val formattedCount = remember(animatedCount) {
        NumberFormat.getIntegerInstance(Locale.US).format(animatedCount)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 580.dp)
            .semantics { isTraversalGroup = true }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Docked floating Material 3 Search Bar
        Surface(
            shape = RoundedCornerShape(18.dp),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search routes or stops",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isFocused = it.isFocused }
                                .testTag("global_search_input")
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    // Live pulse pill badge inside the search bar
                    Surface(
                        color = if (feedStatus.isOffline) MaterialTheme.colorScheme.errorContainer
                        else LivePulseGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("live_counter_badge")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            if (feedStatus.isOffline) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.error)
                                )
                            } else {
                                LivePulseDot(color = LivePulseGreen, size = 7.dp)
                            }
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (feedStatus.isOffline) "Offline" else "$formattedCount Live",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (feedStatus.isOffline) MaterialTheme.colorScheme.error
                                else LivePulseGreen
                            )
                        }
                    }

                    if (searchQuery.isNotEmpty() || hasActiveSelection || selectedCategory != ServiceCategory.ALL) {
                        IconButton(
                            onClick = {
                                focusManager.clearFocus()
                                onResetAll()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Reset search and map selection"
                            )
                        }
                    }
                }

                // Instant Autocomplete Results (Routes & Stops)
                AnimatedVisibility(
                    visible = showSuggestions,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .testTag("search_autocomplete_list")
                        ) {
                            if (autocompleteRoutes.isNotEmpty()) {
                                item(key = "ac_hdr_routes") {
                                    Text(
                                        text = "ROUTES",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                    )
                                }
                                items(autocompleteRoutes, key = { "ac_r_${it.routeId}" }) { route ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                focusManager.clearFocus()
                                                onSelectRouteSuggestion(route.routeId)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Bus3DAvatar(category = route.category, size = 30.dp)
                                        Spacer(Modifier.width(8.dp))
                                        RouteBadgePill(shortName = route.shortName, category = route.category)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = route.longName.ifBlank { route.category.displayName },
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (route.activeBusCount > 0) {
                                            Text(
                                                text = "${route.activeBusCount} live",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LivePulseGreen
                                            )
                                        }
                                    }
                                }
                            }

                            if (autocompleteStops.isNotEmpty()) {
                                item(key = "ac_hdr_stops") {
                                    Text(
                                        text = "BUS STOPS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                    )
                                }
                                items(autocompleteStops, key = { "ac_s_${it.stopId}" }) { stop ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                focusManager.clearFocus()
                                                onSelectStopSuggestion(stop.stopId)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stop.stopName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (stop.stopCode.isNotBlank()) {
                                                Text(
                                                    text = "Stop #${stop.stopCode}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        stop.distanceMeters?.let { dist ->
                                            Text(
                                                text = BengaluruTransitReference.formatDistance(dist),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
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

        // Scrollable LazyRow of Service Category FilterChips
        ServiceCategoryChipRow(
            selectedCategory = selectedCategory,
            onCategorySelected = onCategorySelected
        )
    }
}

@Composable
fun ServiceCategoryChipRow(
    selectedCategory: ServiceCategory,
    onCategorySelected: (ServiceCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(ServiceCategory.entries, key = { it.name }) { category ->
            val selected = selectedCategory == category
            val catColor = category.toComposeColor()
            FilterChip(
                selected = selected,
                onClick = { onCategorySelected(category) },
                label = {
                    Text(
                        text = category.shortLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                },
                leadingIcon = if (category != ServiceCategory.ALL) {
                    {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (selected) Color.White else catColor)
                        )
                    }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = catColor,
                    selectedLabelColor = Color.White,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("filter_chip_${category.name.lowercase()}")
            )
        }
    }
}

@Composable
fun MetroOverlayFilterBar(
    statusFilter: MetroOperationalFilter,
    selectedLine: MetroLineColor?,
    onStatusFilterSelected: (MetroOperationalFilter) -> Unit,
    onLineSelected: (MetroLineColor?) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 580.dp)
            .padding(horizontal = 12.dp)
            .testTag("metro_overlay_filter_bar")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "metro_hdr_icon") {
                Icon(
                    imageVector = Icons.Default.Subway,
                    contentDescription = "Namma Metro filters",
                    tint = MetroPurple,
                    modifier = Modifier.size(18.dp)
                )
            }
            items(MetroOperationalFilter.entries, key = { "mf_${it.name}" }) { filter ->
                val selected = statusFilter == filter
                val chipColor = when (filter) {
                    MetroOperationalFilter.ALL -> MaterialTheme.colorScheme.primary
                    MetroOperationalFilter.ACTIVE -> LivePulseGreen
                    MetroOperationalFilter.IN_PROGRESS -> DelayOrange
                }
                FilterChip(
                    selected = selected,
                    onClick = { onStatusFilterSelected(filter) },
                    label = {
                        Text(
                            text = filter.shortLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = chipColor,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("map_metro_status_${filter.name.lowercase()}")
                )
            }
            items(
                items = MetroLineColor.entries.filter { it.matchesFilter(statusFilter) },
                key = { "ml_${it.name}" }
            ) { line ->
                val selected = selectedLine == line
                val lineColor = line.toComposeColor()
                FilterChip(
                    selected = selected,
                    onClick = { onLineSelected(line) },
                    label = {
                        Text(
                            text = line.shortName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (selected) Color.White else lineColor)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = lineColor,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("map_metro_line_${line.name.lowercase()}")
                )
            }
        }
    }
}

@Composable
fun OfflineWarningBanner(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("offline_warning_banner")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Live feed offline. Static routes & schedules remain available offline.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = onRetry,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("offline_retry_button")
            ) {
                Text(
                    text = stringResource(R.string.retry),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
fun SelectedVehicleCard(
    vehicle: LiveVehicle,
    routeDetail: RouteDetail?,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit,
    onClose: () -> Unit,
    onInspectRoute: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val nowSec = System.currentTimeMillis() / 1000L
    val ageSec = (nowSec - vehicle.timestampEpochSec).coerceAtLeast(0L)
    val ageLabel = when {
        ageSec < 60 -> "${ageSec}s ago"
        ageSec < 3600 -> "${ageSec / 60}m ago"
        else -> "${ageSec / 3600}h ago"
    }
    val stopCount = routeDetail?.directions?.firstOrNull()?.stops?.size ?: 0
    val headerTitle = vehicle.routeLongName.ifBlank {
        vehicle.headsign.ifBlank { vehicle.category.displayName }
    }
    val animatedSpeed by animateFloatAsState(
        targetValue = vehicle.speedKmh,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "vehicle_speed_anim"
    )
    val followContainerColor by animateColorAsState(
        targetValue = if (isFollowing) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "follow_bg_color"
    )
    val followContentColor by animateColorAsState(
        targetValue = if (isFollowing) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurface,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "follow_fg_color"
    )

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("selected_vehicle_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isFollowing) {
                        val pulseTransition = rememberInfiniteTransition(label = "follow_avatar_pulse")
                        val haloScale by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = 1.24f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "follow_halo_scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .scale(haloScale)
                                .clip(CircleShape)
                                .background(vehicle.category.toComposeColor().copy(alpha = 0.22f))
                        )
                    }
                    Bus3DAvatar(
                        category = vehicle.category,
                        size = 50.dp
                    )
                }
                Spacer(Modifier.width(10.dp))
                RouteBadgePill(
                    shortName = vehicle.routeShortName,
                    category = vehicle.category
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = vehicle.category.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = vehicle.category.toComposeColor()
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_vehicle_card_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Dismiss bus details"
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TelemetryChip(
                    icon = Icons.Default.DirectionsBus,
                    label = "Vehicle",
                    value = vehicle.label.ifBlank { vehicle.vehicleId },
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    icon = Icons.Default.Speed,
                    label = "Speed",
                    value = String.format(Locale.US, "%.0f km/h", animatedSpeed),
                    modifier = Modifier.weight(1f)
                )
                TelemetryChip(
                    icon = Icons.Outlined.Schedule,
                    label = "Updated",
                    value = ageLabel,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = onToggleFollow,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = followContainerColor,
                        contentColor = followContentColor
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("follow_bus_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isFollowing) Icons.Default.GpsFixed else Icons.Default.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isFollowing) "Following" else "Follow Bus",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (vehicle.routeId.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onInspectRoute(vehicle.routeId) },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inspect_vehicle_route_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Route,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (stopCount > 0) "$stopCount Stops" else "Route Stops",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryChip(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptySearchState(
    title: String,
    subtitle: String,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Bus3DAvatar(category = ServiceCategory.ORDINARY, size = 64.dp)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                shadowElevation = 3.dp,
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.SearchOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(14.dp))
        FilledTonalButton(
            onClick = onResetFilters,
            modifier = Modifier.testTag("empty_reset_filters_button")
        ) {
            Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text("Reset Filters")
        }
    }
}

@Composable
fun LocationRationaleDialog(
    onConfirm: () -> Unit,
    onBrowseManually: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Enable Location for Nearby Stops",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = "Bengaluru BMTC Bus Explorer uses your GPS location to sort nearby bus stops by walking distance and center the live map around you. You can also browse and search all stops manually without location access.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Allow Location")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onBrowseManually,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Browse All Stops")
            }
        }
    )
}

@Composable
fun GtfsLoadingOverlay(
    syncState: GtfsSyncState,
    onRetry: () -> Unit
) {
    val visible = syncState !is GtfsSyncState.Ready
    val infiniteTransition = rememberInfiniteTransition(label = "gtfs_avatars")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_float"
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            BmtcNavy.copy(alpha = 0.94f),
                            Color(0xFF062338).copy(alpha = 0.96f)
                        )
                    )
                )
                .padding(24.dp)
        ) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(28.dp)
                ) {
                    if (syncState is GtfsSyncState.Error) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy((-14).dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Bus3DAvatar(
                                category = ServiceCategory.VAJRA_AC,
                                size = 62.dp,
                                modifier = Modifier.offset(y = (-floatOffset).dp)
                            )
                            Bus3DAvatar(
                                category = ServiceCategory.ORDINARY,
                                size = 70.dp,
                                modifier = Modifier.offset(y = floatOffset.dp)
                            )
                            Metro3DAvatar(
                                line = MetroLineColor.PURPLE,
                                size = 62.dp,
                                modifier = Modifier.offset(y = (-floatOffset).dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = if (syncState is GtfsSyncState.Error) "Network Sync Needed"
                        else stringResource(R.string.loading_network),
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(8.dp))

                    when (syncState) {
                        is GtfsSyncState.Checking -> {
                            Text(
                                text = "Checking offline GTFS schedule cache…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(18.dp))
                            LinearProgressIndicator(
                                color = BmtcCyan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }

                        is GtfsSyncState.Downloading -> {
                            val pct = (syncState.progress * 100).toInt().coerceIn(0, 100)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = syncState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { syncState.progress },
                                color = BmtcNavy,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }

                        is GtfsSyncState.Parsing -> {
                            val pct = (syncState.progress * 100).toInt().coerceIn(0, 100)
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${syncState.stage}: ${syncState.detail}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = DelayOrange
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { syncState.progress },
                                color = BmtcAmber,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }

                        is GtfsSyncState.Error -> {
                            Text(
                                text = syncState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(20.dp))
                            Button(
                                onClick = onRetry,
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("retry_gtfs_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.retry))
                            }
                        }

                        is GtfsSyncState.Ready -> Unit
                    }
                }
            }
        }
    }
}
