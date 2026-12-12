package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.oauth.OAuthManager
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.OAuthTokenRecord
import com.example.domain.model.PermissionStatus
import com.example.domain.model.PlatformPermission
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformIntegrationScreen(
    platform: SocialPlatform,
    account: ConnectedAccount?,
    tokenRecord: OAuthTokenRecord?,
    permissions: List<PlatformPermission>,
    posts: List<SocialPost>,
    oauthReady: Boolean,
    onBack: () -> Unit,
    onStartOAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenApiSetup: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNoirGlass.current
    val accent = if (platform == SocialPlatform.TIKTOK) glass.tiktokAccent else glass.instagramAccent
    val platformPerms = permissions.filter { it.platformEnum() == platform }
    val platformPosts = posts.filter { it.platformEnum() == platform }
    val status = account?.statusEnum() ?: ConnectionStatus.CONFIG_REQUIRED

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${platform.displayName} Integration") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("platform_back_button")) {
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
                NoirGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentGlow = accent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(platform = platform)
                        StatusPill(
                            text = status.label,
                            tone = when (status) {
                                ConnectionStatus.CONNECTED -> glass.successAccent
                                ConnectionStatus.EXPIRED, ConnectionStatus.REVOKED -> glass.errorAccent
                                else -> glass.warningAccent
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (!account?.handle.isNullOrBlank()) "@${account?.handle}" else account?.displayName ?: "${platform.displayName} Not Connected",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!account?.bio.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = account?.bio.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricStatBlock(
                            label = "Followers",
                            value = if (status == ConnectionStatus.CONNECTED) formatCompactNumber(account?.followerCount ?: 0L) else "—",
                            accent = accent
                        )
                        MetricStatBlock(
                            label = "Following",
                            value = if (status == ConnectionStatus.CONNECTED) formatCompactNumber(account?.followingCount ?: 0L) else "—"
                        )
                        MetricStatBlock(
                            label = "Media",
                            value = if (status == ConnectionStatus.CONNECTED) formatCompactNumber(account?.mediaCount ?: 0L) else "—"
                        )
                    }
                    if (!account?.lastError.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NoirBannerNotice(
                            title = "Account Notice",
                            message = account?.lastError.orEmpty(),
                            isError = true
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (status != ConnectionStatus.CONNECTED) {
                            Button(
                                onClick = {
                                    if (oauthReady) onStartOAuth() else onOpenApiSetup()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("connect_${platform.name.lowercase()}_button")
                            ) {
                                Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (oauthReady) "Authorize OAuth" else "Configure Keys")
                            }
                        } else {
                            Button(
                                onClick = onSyncNow,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Official API")
                            }
                            OutlinedButton(
                                onClick = onDisconnect,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = glass.errorAccent)
                            ) {
                                Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Disconnect")
                            }
                        }
                        FilledTonalButton(
                            onClick = { OAuthManager.openOfficialPlatformApp(context, platform) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open official app", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Token Lifecycle & Official API Boundaries
            item {
                NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Token & API Compliance",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Token State: ${tokenRecord?.stateEnum()?.label ?: "Not Authorized"} • Backend Managed: ${tokenRecord?.backendManaged ?: true}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (platform == SocialPlatform.TIKTOK) {
                            "Official scope boundary: TikTok Open API does not expose For You feed recommendations, private videos, or DMs. Direct publishing requires Content Posting API audit."
                        } else {
                            "Official scope boundary: Instagram Publishing, Comments, Messaging, and Insights require a Business or Creator Professional account and Meta App Review."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                NoirSectionHeader(
                    title = "Official Scopes & Capabilities",
                    subtitle = "${platformPerms.count { it.statusEnum() == PermissionStatus.GRANTED }}/${platformPerms.size} granted"
                )
            }

            items(platformPerms, key = { it.id }) { perm ->
                val tone = when (perm.statusEnum()) {
                    PermissionStatus.GRANTED -> glass.successAccent
                    PermissionStatus.PENDING_REVIEW -> glass.warningAccent
                    PermissionStatus.EXPIRED, PermissionStatus.UNAVAILABLE -> glass.errorAccent
                    PermissionStatus.MISSING -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = perm.scopeName,
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                        StatusPill(text = perm.statusEnum().label, tone = tone)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = perm.capabilityName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = perm.rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item {
                NoirSectionHeader(
                    title = "Owned ${platform.displayName} Content",
                    subtitle = "Retrieved from official APIs only"
                )
            }

            if (platformPosts.isEmpty()) {
                item {
                    NoirBannerNotice(
                        title = "No Synced ${platform.displayName} Posts Yet",
                        message = "Connect an authorized account with read scope (${if (platform == SocialPlatform.TIKTOK) "video.list" else "instagram_business_basic"}) and tap Sync Official API."
                    )
                }
            } else {
                items(platformPosts, key = { it.id }) { post ->
                    NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(text = post.mediaType, tone = accent)
                            FilledTonalButton(
                                onClick = { OAuthManager.openOfficialPlatformApp(context, platform, post.permalink) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Open in App")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = post.caption.ifBlank { "(No caption)" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (post.metricsAvailable) {
                                "${formatCompactNumber(post.viewCount)} views • ${formatCompactNumber(post.likeCount)} likes • ${formatCompactNumber(post.commentCount)} comments"
                            } else {
                                "Detailed insights unavailable for current scope"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
