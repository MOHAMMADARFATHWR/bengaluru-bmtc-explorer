package com.example.ui.tabs

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.FleetAnalytics
import com.example.domain.model.ServiceCategory
import com.example.ui.components.Bus3DAvatar
import com.example.ui.components.LivePulseDot
import com.example.ui.components.RouteBadgePill
import com.example.ui.theme.DelayOrange
import com.example.ui.theme.FeederPurple
import com.example.ui.theme.LivePulseGreen
import com.example.ui.theme.OrdinaryBlue
import com.example.ui.theme.VajraRed
import com.example.ui.theme.VayuTeal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tab 6: Dashboard — Hero KPI Row (Total Active Buses, Active Routes, GTFS-RT Feed Health),
 * Proportional Stacked Fleet Breakdown bar + 2x2 category cards, and Top 10 Live Routes Leaderboard.
 */
@Composable
fun DashboardTab(
    analytics: FleetAnalytics,
    isRefreshing: Boolean,
    onRefreshLive: () -> Unit,
    onResyncGtfs: () -> Unit,
    onRouteClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    val lastSyncLabel = if (analytics.feedStatus.lastSyncEpochSec > 0L) {
        timeFormat.format(Date(analytics.feedStatus.lastSyncEpochSec * 1000L))
    } else "—"
    val healthLabel = when {
        analytics.feedStatus.isOffline -> "Offline"
        analytics.feedStatus.isHealthy -> "Healthy"
        else -> "Stale"
    }
    val healthColor = when {
        analytics.feedStatus.isOffline -> MaterialTheme.colorScheme.error
        analytics.feedStatus.isHealthy -> LivePulseGreen
        else -> DelayOrange
    }
    val numberFmt = NumberFormat.getIntegerInstance(Locale.US)
    val animatedActiveBuses by animateIntAsState(
        targetValue = analytics.totalActiveBuses,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "kpi_active_buses"
    )
    val animatedActiveRoutes by animateIntAsState(
        targetValue = analytics.activeRoutesCount,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "kpi_active_routes"
    )

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_list")
    ) {
        // Hero KPI Row: Active Buses, Active Routes, Feed Health
        item(key = "hero_kpis") {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                KpiCard(
                    label = "Active Buses",
                    value = numberFmt.format(animatedActiveBuses),
                    subtitle = String.format(Locale.US, "%.0f km/h avg", analytics.averageSpeedKmh),
                    accentColor = LivePulseGreen,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    label = "Active Routes",
                    value = numberFmt.format(animatedActiveRoutes),
                    subtitle = "Live now",
                    accentColor = OrdinaryBlue,
                    modifier = Modifier.weight(1f)
                )
                KpiCard(
                    label = "Feed Health",
                    value = healthLabel,
                    subtitle = lastSyncLabel,
                    accentColor = healthColor,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Feed Health & Sync Actions Card
        item(key = "feed_health_card") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (analytics.feedStatus.isHealthy && !analytics.feedStatus.isOffline) {
                                LivePulseDot(color = LivePulseGreen, size = 9.dp)
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(healthColor)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = analytics.feedStatus.statusMessage,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Sync $lastSyncLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilledTonalButton(
                            onClick = onRefreshLive,
                            enabled = !isRefreshing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_refresh_live_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRefreshing) "Syncing…" else "Refresh Live")
                        }
                        OutlinedButton(
                            onClick = onResyncGtfs,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("dashboard_resync_gtfs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Re-sync GTFS")
                        }
                    }
                }
            }
        }

        // Proportional Stacked Fleet Breakdown Visual Bar & 2x2 Cards
        item(key = "fleet_breakdown") {
            val total = analytics.totalActiveBuses.coerceAtLeast(1)
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "Fleet Breakdown by Service Category",
                        style = MaterialTheme.typography.titleMedium
                    )

                    // Proportional stacked progress bar
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        val segments = listOf(
                            analytics.ordinaryCount to OrdinaryBlue,
                            analytics.vajraCount to VajraRed,
                            analytics.vayuVajraCount to VayuTeal,
                            analytics.metroFeederCount to FeederPurple
                        )
                        segments.forEachIndexed { idx, (count, color) ->
                            val targetWeight = count.toFloat().coerceAtLeast(0.001f)
                            val animatedWeight by animateFloatAsState(
                                targetValue = targetWeight,
                                animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                                label = "bar_seg_$idx"
                            )
                            if (count > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(animatedWeight)
                                        .fillMaxHeight()
                                        .background(color)
                                )
                            }
                        }
                    }

                    // 2x2 Breakdown Cards
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FleetCategoryCard(
                                category = ServiceCategory.ORDINARY,
                                label = "Ordinary",
                                count = analytics.ordinaryCount,
                                total = total,
                                color = OrdinaryBlue,
                                modifier = Modifier.weight(1f)
                            )
                            FleetCategoryCard(
                                category = ServiceCategory.VAJRA_AC,
                                label = "Vajra AC",
                                count = analytics.vajraCount,
                                total = total,
                                color = VajraRed,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            FleetCategoryCard(
                                category = ServiceCategory.VAYU_VAJRA,
                                label = "Vayu Vajra",
                                count = analytics.vayuVajraCount,
                                total = total,
                                color = VayuTeal,
                                modifier = Modifier.weight(1f)
                            )
                            FleetCategoryCard(
                                category = ServiceCategory.METRO_FEEDER,
                                label = "Metro Feeder",
                                count = analytics.metroFeederCount,
                                total = total,
                                color = FeederPurple,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Top 10 Live Routes Leaderboard
        item(key = "top_routes_hdr") {
            Text(
                text = "Top 10 Live Routes Leaderboard",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        itemsIndexed(
            items = analytics.topRoutes.take(10),
            key = { _, item -> item.routeId }
        ) { index, item ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onRouteClick(item.routeId) }
                    .testTag("leaderboard_route_${item.routeId}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "#${index + 1}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (index < 3) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(28.dp)
                    )
                    Bus3DAvatar(
                        category = item.category,
                        size = 36.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    RouteBadgePill(
                        shortName = item.shortName,
                        category = item.category
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = item.longName.ifBlank { item.category.displayName },
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = LivePulseGreen.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${item.liveCount} buses",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LivePulseGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FleetCategoryCard(
    category: ServiceCategory,
    label: String,
    count: Int,
    total: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val pct = ((count.toFloat() / total.toFloat()) * 100f).toInt().coerceIn(0, 100)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Bus3DAvatar(category = category, size = 34.dp)
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = color
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "($pct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
