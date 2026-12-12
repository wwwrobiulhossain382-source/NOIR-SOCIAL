package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PermMedia
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppNotification
import com.example.domain.model.CheckState
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.PostDraft
import com.example.domain.model.PublishingResult
import com.example.domain.model.ReadinessReport
import com.example.domain.model.ResultStatus
import com.example.domain.model.SocialPlatform
import com.example.ui.theme.LocalNoirGlass
import com.example.ui.theme.MetricStatBlock
import com.example.ui.theme.NoirGlassCard
import com.example.ui.theme.NoirSectionHeader
import com.example.ui.theme.PlatformBadge
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatCompactNumber

@Composable
fun HomeDashboardScreen(
    displayName: String,
    isDemoMode: Boolean = false,
    accounts: List<ConnectedAccount>,
    drafts: List<PostDraft>,
    publishingResults: List<PublishingResult>,
    notifications: List<AppNotification>,
    unreadMessagesCount: Int = 0,
    pendingCommentsCount: Int = 0,
    scheduledCount: Int = 0,
    readiness: ReadinessReport,
    onNavigate: (String) -> Unit,
    onHaptic: () -> Unit
) {
    val glass = LocalNoirGlass.current
    val tiktokAccount = accounts.firstOrNull { it.platformEnum() == SocialPlatform.TIKTOK }
    val igAccount = accounts.firstOrNull { it.platformEnum() == SocialPlatform.INSTAGRAM }
    val unreadNotifs = notifications.count { !it.read }
    val readyCount = readiness.checkItems.count { it.state == CheckState.CONFIGURED }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_feed_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NOIR SOCIAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.tiktokAccent
                    )
                    Text(
                        text = "Studio Command",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isDemoMode) {
                            "Demo Mode • $displayName (No Account Login)"
                        } else {
                            "Signed in as $displayName"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = glass.glassElevated,
                    modifier = Modifier.testTag("notifications_button")
                ) {
                    IconButton(onClick = {
                        onHaptic()
                        onNavigate(NoirRoutes.NOTIFICATIONS)
                    }) {
                        Box {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Open notifications",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            if (unreadNotifs > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = glass.instagramAccent,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(9.dp)
                                ) {}
                            }
                        }
                    }
                }
            }
        }

        // Flagship Glass Hero Readiness Card
        item {
            NoirGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = glass.tiktokAccent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_noir_hero_banner_1797092706099),
                        contentDescription = "Noir Social studio art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatusPill(
                            text = if (isDemoMode) {
                                "Demo Sandbox Ready"
                            } else {
                                "API Readiness $readyCount/${readiness.checkItems.size}"
                            },
                            tone = if (isDemoMode || readyCount == readiness.checkItems.size) glass.successAccent else glass.warningAccent
                        )
                        Text(
                            text = if (isDemoMode) "Explore Studio Without Login" else "Official OAuth & Capability Control",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = when {
                        isDemoMode -> "All 12 creator modules are unlocked locally. Compose a post, reply to comments/messages, or review insights—then sign in anytime to go live."
                        readyCount < readiness.checkItems.size -> "Some platform keys or App Review permissions are still pending. Complete Guided API Setup to activate live OAuth & publishing."
                        else -> "All official integrations and HTTPS backend checks are configured."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onHaptic()
                            onNavigate(NoirRoutes.PUBLISH)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_studio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Publish,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Post")
                    }
                    FilledTonalButton(
                        onClick = {
                            onHaptic()
                            onNavigate(NoirRoutes.API_SETUP)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("guided_api_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("API Setup")
                    }
                }
            }
        }

        // Quick Action Focus Strip
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricStatBlock(
                        label = "Unread DMs",
                        value = unreadMessagesCount.toString(),
                        sublabel = "Tap Inbox",
                        accent = glass.instagramAccent,
                        modifier = Modifier.clickable { onHaptic(); onNavigate(NoirRoutes.INBOX) }
                    )
                    MetricStatBlock(
                        label = "Open Comments",
                        value = pendingCommentsCount.toString(),
                        sublabel = "Needs reply",
                        accent = glass.tiktokAccent,
                        modifier = Modifier.clickable { onHaptic(); onNavigate(NoirRoutes.ENGAGEMENT) }
                    )
                    MetricStatBlock(
                        label = "Scheduled",
                        value = scheduledCount.toString(),
                        sublabel = "Calendar",
                        accent = glass.successAccent,
                        modifier = Modifier.clickable { onHaptic(); onNavigate(NoirRoutes.CALENDAR) }
                    )
                }
            }
        }

        // Separate TikTok & Instagram Account Cards with Clear Platform Indicators
        item {
            NoirSectionHeader(
                title = "Official Channels",
                subtitle = "Independent OAuth state & capability readiness"
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ChannelStatusCard(
                    platform = SocialPlatform.TIKTOK,
                    account = tiktokAccount,
                    oauthReady = readiness.tiktokOAuthReady,
                    onClick = {
                        onHaptic()
                        onNavigate(NoirRoutes.ACCOUNT_TIKTOK)
                    },
                    modifier = Modifier.testTag("tiktok_channel_card")
                )
                ChannelStatusCard(
                    platform = SocialPlatform.INSTAGRAM,
                    account = igAccount,
                    oauthReady = readiness.instagramOAuthReady,
                    onClick = {
                        onHaptic()
                        onNavigate(NoirRoutes.ACCOUNT_INSTAGRAM)
                    },
                    modifier = Modifier.testTag("instagram_channel_card")
                )
            }
        }

        // Quick Module Strip (All 12 Modules Reachable)
        item {
            NoirSectionHeader(
                title = "Creator Modules",
                subtitle = "Workspace tools & management hubs"
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    QuickModuleTile(
                        title = "Media Library",
                        subtitle = "Photo Picker & reuse",
                        icon = Icons.Rounded.PermMedia,
                        accent = glass.tiktokAccent,
                        onClick = { onHaptic(); onNavigate(NoirRoutes.MEDIA_LIBRARY) },
                        modifier = Modifier.testTag("module_media_library")
                    )
                }
                item {
                    QuickModuleTile(
                        title = "Calendar",
                        subtitle = "Queue & schedule",
                        icon = Icons.Rounded.CalendarMonth,
                        accent = glass.instagramAccent,
                        onClick = { onHaptic(); onNavigate(NoirRoutes.CALENDAR) },
                        modifier = Modifier.testTag("module_calendar")
                    )
                }
                item {
                    QuickModuleTile(
                        title = "Engagement",
                        subtitle = "Comments & metrics",
                        icon = Icons.Rounded.Forum,
                        accent = glass.successAccent,
                        onClick = { onHaptic(); onNavigate(NoirRoutes.ENGAGEMENT) },
                        modifier = Modifier.testTag("module_engagement")
                    )
                }
                item {
                    QuickModuleTile(
                        title = "Notifications",
                        subtitle = "$unreadNotifs unread alert(s)",
                        icon = Icons.Rounded.Notifications,
                        accent = glass.warningAccent,
                        onClick = { onHaptic(); onNavigate(NoirRoutes.NOTIFICATIONS) },
                        modifier = Modifier.testTag("module_notifications")
                    )
                }
                item {
                    QuickModuleTile(
                        title = "Settings",
                        subtitle = "Theme & security",
                        icon = Icons.Rounded.Tune,
                        accent = MaterialTheme.colorScheme.primary,
                        onClick = { onHaptic(); onNavigate(NoirRoutes.SETTINGS) },
                        modifier = Modifier.testTag("module_settings")
                    )
                }
            }
        }

        // Workspace Activity Summary
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                NoirSectionHeader(
                    title = "Publishing & Draft Pipeline",
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = null,
                            tint = glass.tiktokAccent
                        )
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricStatBlock(
                        label = "Saved Drafts",
                        value = drafts.size.toString(),
                        sublabel = if (isDemoMode) "Local sandbox" else "Firestore synced"
                    )
                    MetricStatBlock(
                        label = "Published Runs",
                        value = publishingResults.count { it.statusEnum() == ResultStatus.PUBLISHED }.toString(),
                        sublabel = "Verified API posts",
                        accent = glass.successAccent
                    )
                    MetricStatBlock(
                        label = "Blocked / Failed",
                        value = publishingResults.count {
                            it.statusEnum() == ResultStatus.FAILED || it.statusEnum() == ResultStatus.BLOCKED_MISSING_SCOPE
                        }.toString(),
                        sublabel = "Recoverable",
                        accent = glass.warningAccent
                    )
                }
            }
        }

        if (publishingResults.isNotEmpty()) {
            item {
                NoirSectionHeader(
                    title = "Recent Platform Operations",
                    subtitle = "Independent per-platform result tracking"
                )
            }
            items(publishingResults.take(4), key = { it.id }) { res ->
                val tone = when (res.statusEnum()) {
                    ResultStatus.PUBLISHED -> glass.successAccent
                    ResultStatus.FAILED, ResultStatus.BLOCKED_MISSING_SCOPE -> glass.errorAccent
                    else -> glass.warningAccent
                }
                NoirGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(platform = res.platformEnum())
                        StatusPill(text = res.statusEnum().label, tone = tone)
                    }
                    if (!res.errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = res.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelStatusCard(
    platform: SocialPlatform,
    account: ConnectedAccount?,
    oauthReady: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalNoirGlass.current
    val accent = if (platform == SocialPlatform.TIKTOK) glass.tiktokAccent else glass.instagramAccent
    val status = account?.statusEnum() ?: ConnectionStatus.CONFIG_REQUIRED
    val statusTone = when (status) {
        ConnectionStatus.CONNECTED -> glass.successAccent
        ConnectionStatus.OAUTH_READY -> accent
        ConnectionStatus.EXPIRED, ConnectionStatus.REVOKED -> glass.errorAccent
        else -> glass.warningAccent
    }
    val statusText = when {
        status == ConnectionStatus.CONNECTED -> "Connected"
        oauthReady && status == ConnectionStatus.CONFIG_REQUIRED -> "OAuth Ready"
        else -> status.label
    }

    NoirGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        accentGlow = accent
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlatformBadge(platform = platform)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusPill(text = statusText, tone = statusTone)
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Open ${platform.displayName} hub",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (!account?.handle.isNullOrBlank()) "@${account?.handle}" else account?.displayName ?: "${platform.displayName} Official Account",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (status == ConnectionStatus.CONNECTED) {
                "${formatCompactNumber(account?.followerCount ?: 0L)} followers • ${account?.mediaCount ?: 0} posts • ${account?.accountTypeEnum()?.label}"
            } else if (platform == SocialPlatform.TIKTOK) {
                "Login Kit + Content Posting API • Tap to view scopes, videos, or authorize"
            } else {
                "Instagram Professional API (Business/Creator) • Tap to view insights, posts, or authorize"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun QuickModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NoirGlassCard(
        modifier = modifier
            .width(156.dp)
            .clickable(onClick = onClick),
        cornerRadius = 20.dp,
        accentGlow = accent
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
