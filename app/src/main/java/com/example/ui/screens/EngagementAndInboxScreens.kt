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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.oauth.OAuthManager
import com.example.domain.model.InboxConversation
import com.example.domain.model.PlatformCapabilitySummary
import com.example.domain.model.SocialComment
import com.example.domain.model.SocialPlatform
import com.example.domain.model.SocialPost
import com.example.ui.theme.LocalNoirGlass
import com.example.ui.theme.NoirBannerNotice
import com.example.ui.theme.NoirGlassCard
import com.example.ui.theme.NoirSectionHeader
import com.example.ui.theme.PlatformBadge
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatCompactNumber

@Composable
fun UnifiedInboxScreen(
    conversations: List<InboxConversation>,
    capabilities: PlatformCapabilitySummary,
    onSendReply: (threadId: String, message: String) -> Unit,
    onOpenApiSetup: () -> Unit,
    onOpenEngagement: () -> Unit
) {
    val glass = LocalNoirGlass.current
    var activeThreadId by remember { mutableStateOf<String?>(null) }
    var replyDraft by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NoirSectionHeader(
                title = "Unified Inbox",
                subtitle = "Authorized messaging & official platform compliance",
                trailing = {
                    FilledTonalButton(
                        onClick = onOpenEngagement,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("inbox_to_engagement_button")
                    ) {
                        Text("Comments")
                    }
                }
            )
        }

        // Show active conversations first when Messaging is enabled so creators can reply immediately
        if (conversations.isNotEmpty()) {
            item {
                NoirSectionHeader(
                    title = "Active Conversations",
                    subtitle = "${conversations.count { it.unreadCount > 0 }} unread • Instagram Professional"
                )
            }
            items(conversations, key = { it.id }) { conv ->
                NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.participantName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "@${conv.participantHandle}${conv.lastMessageAtIso?.let { " • $it" }.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.instagramAccent
                            )
                        }
                        if (conv.unreadCount > 0) {
                            StatusPill(text = "${conv.unreadCount} unread", tone = glass.instagramAccent)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = conv.lastMessagePreview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (capabilities.instagramMessaging) {
                        Spacer(modifier = Modifier.height(8.dp))
                        if (activeThreadId == conv.externalThreadId) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf("Thanks! Let's collab", "Sending details now", "Appreciate you!")) { quick ->
                                    FilterChip(
                                        selected = replyDraft == quick,
                                        onClick = { replyDraft = quick },
                                        label = { Text(quick) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = replyDraft,
                                    onValueChange = { replyDraft = it },
                                    label = { Text("Reply") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        onSendReply(conv.externalThreadId, replyDraft)
                                        replyDraft = ""
                                        activeThreadId = null
                                    }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply")
                                }
                            }
                        } else {
                            FilledTonalButton(
                                onClick = { activeThreadId = conv.externalThreadId },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Reply")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                NoirBannerNotice(
                    title = "No Synced Conversations",
                    message = "Once Instagram Professional Messaging is approved and synced via your HTTPS backend, threads appear here."
                )
            }
        }

        // Instagram Professional Messaging Gate
        item {
            NoirGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = glass.instagramAccent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformBadge(platform = SocialPlatform.INSTAGRAM)
                    StatusPill(
                        text = if (capabilities.instagramMessaging) "Messaging Active" else "Approval Required",
                        tone = if (capabilities.instagramMessaging) glass.successAccent else glass.warningAccent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (capabilities.instagramMessaging) {
                        "Instagram Professional Messaging is active. Select any thread above to send a reply."
                    } else {
                        "Requires an Instagram Business/Creator account with granted instagram_business_manage_messages permission and Meta App Review."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!capabilities.instagramMessaging) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenApiSetup,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("inbox_setup_button")
                    ) {
                        Text("View Permission Requirements")
                    }
                }
            }
        }

        // Honest TikTok Official API Boundary Card
        item {
            NoirGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = glass.tiktokAccent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformBadge(platform = SocialPlatform.TIKTOK)
                    StatusPill(
                        text = "Not Supported by Public API",
                        tone = glass.warningAccent,
                        icon = Icons.Rounded.Lock
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "TikTok Direct Messaging is excluded because TikTok's official Open API does not provide third-party access to user DMs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EngagementManagerScreen(
    posts: List<SocialPost>,
    comments: List<SocialComment>,
    capabilities: PlatformCapabilitySummary,
    onBack: () -> Unit,
    onReplyComment: (SocialComment, String) -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNoirGlass.current
    var replyingCommentId by remember { mutableStateOf<String?>(null) }
    var replyText by remember { mutableStateOf("") }
    var onlyUnreplied by remember { mutableStateOf(false) }
    val filteredComments = if (onlyUnreplied) comments.filter { !it.replied } else comments

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Engagement Manager") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("engagement_back_button")) {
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
                NoirBannerNotice(
                    title = "Official API Interaction Rule",
                    message = "Where direct Like, Unlike, Follow, or Unfollow actions are restricted by official TikTok or Instagram APIs, Noir Social provides a direct 'Open in Official App' action."
                )
            }

            item {
                NoirSectionHeader(
                    title = "Owned Post Performance",
                    subtitle = "${posts.size} synced post(s)"
                )
            }

            if (posts.isEmpty()) {
                item {
                    NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("No Owned Posts Synced", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connect TikTok or Instagram and sync your account to inspect likes, comments, views, and open posts in the official app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilledTonalButton(
                                onClick = { OAuthManager.openOfficialPlatformApp(context, SocialPlatform.TIKTOK) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Open TikTok")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            FilledTonalButton(
                                onClick = { OAuthManager.openOfficialPlatformApp(context, SocialPlatform.INSTAGRAM) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Open Instagram")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            } else {
                items(posts, key = { it.id }) { post ->
                    NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PlatformBadge(platform = post.platformEnum())
                            FilledTonalButton(
                                onClick = { OAuthManager.openOfficialPlatformApp(context, post.platformEnum(), post.permalink) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Open in Official App")
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(post.caption.ifBlank { "(No caption)" }, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${formatCompactNumber(post.likeCount)} likes • ${formatCompactNumber(post.commentCount)} comments • ${formatCompactNumber(post.shareCount)} shares • ${formatCompactNumber(post.viewCount)} views",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                NoirSectionHeader(
                    title = "Comments on Eligible Owned Posts",
                    subtitle = if (capabilities.instagramCommentManage) "Instagram comment replies enabled" else "Requires instagram_business_manage_comments"
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !onlyUnreplied,
                        onClick = { onlyUnreplied = false },
                        label = { Text("All (${comments.size})") }
                    )
                    FilterChip(
                        selected = onlyUnreplied,
                        onClick = { onlyUnreplied = true },
                        label = { Text("Needs Reply (${comments.count { !it.replied }})") }
                    )
                }
            }

            if (filteredComments.isEmpty()) {
                item {
                    NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (onlyUnreplied) "All synced comments have been replied to." else "No comments synced yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredComments, key = { it.id }) { comment ->
                    NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("@${comment.authorHandle}", style = MaterialTheme.typography.titleSmall)
                            PlatformBadge(platform = comment.platformEnum())
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(comment.text, style = MaterialTheme.typography.bodyMedium)
                        if (comment.replied && !comment.replyText.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Replied: ${comment.replyText}",
                                style = MaterialTheme.typography.bodySmall,
                                color = glass.successAccent
                            )
                        } else if (comment.canReply && capabilities.instagramCommentManage) {
                            Spacer(modifier = Modifier.height(8.dp))
                            if (replyingCommentId == comment.id) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(listOf("Thank you!", "Tutorial coming soon!", "Check pinned details")) { quick ->
                                        FilterChip(
                                            selected = replyText == quick,
                                            onClick = { replyText = quick },
                                            label = { Text(quick) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it },
                                        label = { Text("Reply") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            onReplyComment(comment, replyText)
                                            replyText = ""
                                            replyingCommentId = null
                                        }
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send reply")
                                    }
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = { replyingCommentId = comment.id },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Reply")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
