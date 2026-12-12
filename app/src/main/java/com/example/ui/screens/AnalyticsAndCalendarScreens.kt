package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnalyticsPeriod
import com.example.domain.model.AnalyticsSnapshot
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.PlatformCapabilitySummary
import com.example.domain.model.ScheduledPost
import com.example.domain.model.ScheduledStatus
import com.example.domain.model.SocialPlatform
import com.example.domain.model.SocialPost
import com.example.ui.theme.LocalNoirGlass
import com.example.ui.theme.MetricStatBlock
import com.example.ui.theme.NoirBannerNotice
import com.example.ui.theme.NoirGlassCard
import com.example.ui.theme.NoirSectionHeader
import com.example.ui.theme.PlatformBadge
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatCompactNumber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AnalyticsDashboardScreen(
    selectedPeriod: AnalyticsPeriod,
    accounts: List<ConnectedAccount>,
    snapshots: List<AnalyticsSnapshot>,
    posts: List<SocialPost>,
    capabilities: PlatformCapabilitySummary,
    onSelectPeriod: (AnalyticsPeriod) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenApiSetup: () -> Unit
) {
    val glass = LocalNoirGlass.current
    var platformFilter by remember { mutableStateOf("COMBINED") }
    val tiktokAccount = accounts.firstOrNull { it.platformEnum() == SocialPlatform.TIKTOK }
    val igAccount = accounts.firstOrNull { it.platformEnum() == SocialPlatform.INSTAGRAM }

    val ttConnected = tiktokAccount?.statusEnum() == ConnectionStatus.CONNECTED
    val igConnected = igAccount?.statusEnum() == ConnectionStatus.CONNECTED

    val periodSnapshots = snapshots.filter {
        it.periodEnum() == selectedPeriod &&
            it.dataAvailable &&
            (platformFilter == "ALL" || it.platform == platformFilter)
    }.ifEmpty {
        snapshots.filter { it.periodEnum() == selectedPeriod && it.dataAvailable }
    }
    val totalFollowers = when (platformFilter) {
        SocialPlatform.TIKTOK.name -> if (ttConnected) tiktokAccount?.followerCount ?: 0L else 0L
        SocialPlatform.INSTAGRAM.name -> if (igConnected) igAccount?.followerCount ?: 0L else 0L
        else -> (if (ttConnected) tiktokAccount?.followerCount ?: 0L else 0L) +
            (if (igConnected) igAccount?.followerCount ?: 0L else 0L)
    }
    val followersKnown = when (platformFilter) {
        SocialPlatform.TIKTOK.name -> ttConnected
        SocialPlatform.INSTAGRAM.name -> igConnected
        else -> ttConnected || igConnected
    }

    val totalViews = periodSnapshots.sumOf { it.views }
    val totalReach = periodSnapshots.sumOf { it.reach }
    val totalImpressions = periodSnapshots.sumOf { it.impressions }
    val totalEngagement = periodSnapshots.sumOf { it.engagement }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NoirSectionHeader(
                title = "Analytics & Insights",
                subtitle = "Verified official metrics only — unavailable scopes labeled",
                trailing = {
                    Button(
                        onClick = onOpenCalendar,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("analytics_to_calendar_button")
                    ) {
                        Text("Calendar")
                    }
                }
            )
        }

        // Period Selector (Daily / Weekly / Monthly) + Platform Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnalyticsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { onSelectPeriod(period) },
                            label = { Text(period.label) },
                            modifier = Modifier.testTag("analytics_period_${period.name.lowercase()}")
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("COMBINED" to "Combined", "TIKTOK" to "TikTok", "INSTAGRAM" to "Instagram").forEach { (key, label) ->
                        FilterChip(
                            selected = platformFilter == key,
                            onClick = { platformFilter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // Combined Summary Metrics
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth(), accentGlow = glass.tiktokAccent) {
                Text("Account Overview", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricStatBlock(
                        label = "Total Followers",
                        value = if (followersKnown) formatCompactNumber(totalFollowers) else "Unavailable",
                        sublabel = if (followersKnown) "Connected accounts" else "Connect account",
                        accent = if (followersKnown) glass.tiktokAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    MetricStatBlock(
                        label = "Reach",
                        value = if (capabilities.instagramInsights && periodSnapshots.isNotEmpty()) formatCompactNumber(totalReach) else "Unavailable",
                        sublabel = if (capabilities.instagramInsights) "${selectedPeriod.label} reach" else "Needs Insights scope",
                        accent = if (capabilities.instagramInsights) glass.instagramAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricStatBlock(
                        label = "Views",
                        value = if (periodSnapshots.isNotEmpty()) formatCompactNumber(totalViews) else "Unavailable",
                        sublabel = "Synced video/reel views"
                    )
                    MetricStatBlock(
                        label = "Impressions",
                        value = if (capabilities.instagramInsights && periodSnapshots.isNotEmpty()) formatCompactNumber(totalImpressions) else "Unavailable",
                        sublabel = "Official API only"
                    )
                    MetricStatBlock(
                        label = "Engagement",
                        value = if (periodSnapshots.isNotEmpty()) formatCompactNumber(totalEngagement) else "Unavailable",
                        sublabel = "Likes + comments"
                    )
                }
            }
        }

        // Historical Chart Card with clear bar labels
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${selectedPeriod.label} Performance Trend", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                if (periodSnapshots.isEmpty()) {
                    NoirBannerNotice(
                        title = "No Historical Insights Synced",
                        message = "Noir Social never fabricates chart numbers. Connect your TikTok or Instagram Professional account and sync official insights to populate ${selectedPeriod.label.lowercase()} charts."
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onOpenApiSetup, shape = RoundedCornerShape(12.dp)) {
                        Text("Check Scope & API Readiness")
                    }
                } else {
                    val displayed = periodSnapshots.takeLast(7)
                    val maxVal = (displayed.maxOfOrNull { it.views.coerceAtLeast(it.reach) } ?: 1L).coerceAtLeast(1L)
                    val barColor = glass.tiktokAccent
                    val secondaryColor = glass.instagramAccent
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .padding(vertical = 8.dp)
                    ) {
                        val count = displayed.size.coerceAtLeast(1)
                        val slotWidth = size.width / count
                        val barWidth = (slotWidth * 0.45f).coerceAtLeast(10f)
                        displayed.forEachIndexed { idx, snap ->
                            val ratio = (snap.views.coerceAtLeast(snap.reach).toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                            val barH = size.height * ratio
                            val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = if (snap.platform == "INSTAGRAM") secondaryColor else barColor,
                                topLeft = Offset(left, size.height - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(12f, 12f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        displayed.forEach { snap ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatCompactNumber(snap.views.coerceAtLeast(snap.reach)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = snap.dateLabel.ifBlank { snap.platform.take(2) },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Platform Comparison
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Platform Comparison", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        PlatformBadge(platform = SocialPlatform.TIKTOK)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (ttConnected) "${formatCompactNumber(tiktokAccount?.followerCount ?: 0L)} followers" else "Not connected",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = if (ttConnected) "${tiktokAccount?.mediaCount ?: 0} videos" else "Grant user.info.stats",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        PlatformBadge(platform = SocialPlatform.INSTAGRAM)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (igConnected) "${formatCompactNumber(igAccount?.followerCount ?: 0L)} followers" else "Not connected",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = if (igConnected) "${igAccount?.mediaCount ?: 0} posts" else "Needs Professional acct",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Top Performing Owned Posts
        if (posts.isNotEmpty()) {
            item {
                NoirSectionHeader(
                    title = "Top Performing Owned Posts",
                    subtitle = "Sorted by views & likes"
                )
            }
            val topPosts = posts.sortedByDescending { it.viewCount + it.likeCount }.take(5)
            items(topPosts, key = { it.id }) { post ->
                NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PlatformBadge(platform = post.platformEnum())
                        StatusPill(text = post.mediaType, tone = glass.tiktokAccent)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(post.caption.ifBlank { "(No caption)" }, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (post.metricsAvailable) {
                            "${formatCompactNumber(post.viewCount)} views • ${formatCompactNumber(post.reachCount)} reach • ${formatCompactNumber(post.likeCount)} likes"
                        } else {
                            "Post insights unavailable for active permissions"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContentCalendarScreen(
    scheduledPosts: List<ScheduledPost>,
    onBack: () -> Unit,
    onCancelScheduled: (String) -> Unit,
    onOpenStudio: () -> Unit
) {
    val glass = LocalNoirGlass.current
    var viewMode by remember { mutableStateOf(AnalyticsPeriod.WEEKLY) }
    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    val now = System.currentTimeMillis()
    val cutoff = when (viewMode) {
        AnalyticsPeriod.DAILY -> now + 24L * 3600_000L
        AnalyticsPeriod.WEEKLY -> now + 7L * 24L * 3600_000L
        AnalyticsPeriod.MONTHLY -> now + 31L * 24L * 3600_000L
    }
    val filtered = scheduledPosts
        .filter { it.scheduledForEpochMs <= cutoff || it.statusEnum() != ScheduledStatus.SCHEDULED }
        .sortedBy { it.scheduledForEpochMs }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Content Calendar") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("calendar_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnalyticsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = viewMode == period,
                            onClick = { viewMode = period },
                            label = { Text(period.label) }
                        )
                    }
                }
            }

            item {
                NoirBannerNotice(
                    title = "Official Scheduling Compliance",
                    message = "Scheduled posts only execute automatically when your HTTPS backend and platform publishing scopes are approved; otherwise they appear clearly as Reminder Only."
                )
            }

            if (filtered.isEmpty()) {
                item {
                    NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No Scheduled Posts in ${viewMode.label} Window", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Open the Publishing Studio to create a draft and schedule it to your TikTok or Instagram queue.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onOpenStudio, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Rounded.Publish, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Publishing Studio")
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { item ->
                    val statusTone = when (item.statusEnum()) {
                        ScheduledStatus.EXECUTED -> glass.successAccent
                        ScheduledStatus.SCHEDULED -> glass.tiktokAccent
                        ScheduledStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                        ScheduledStatus.BLOCKED -> glass.errorAccent
                    }
                    NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlatformBadge(platform = item.platformEnum())
                            StatusPill(text = item.statusEnum().label, tone = statusTone)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = dateFormatter.format(Date(item.scheduledForEpochMs)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.caption.ifBlank { "(No caption)" },
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${item.modeEnum().label}${item.statusNote?.let { " • $it" }.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.statusEnum() == ScheduledStatus.SCHEDULED) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onCancelScheduled(item.id) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Cancel, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancel Scheduled Post")
                            }
                        }
                    }
                }
            }
        }
    }
}
