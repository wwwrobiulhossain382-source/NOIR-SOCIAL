package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.MediaValidationResult
import com.example.domain.model.MediaFileItem
import com.example.domain.model.MediaKind
import com.example.domain.model.PostDraft
import com.example.domain.model.PublishingResult
import com.example.domain.model.ReadinessReport
import com.example.domain.model.ResultStatus
import com.example.domain.model.SocialPlatform
import com.example.domain.model.TikTokPrivacy
import com.example.ui.theme.LocalNoirGlass
import com.example.ui.theme.NoirBannerNotice
import com.example.ui.theme.NoirGlassCard
import com.example.ui.theme.NoirSectionHeader
import com.example.ui.theme.PlatformBadge
import com.example.ui.theme.StatusPill
import com.example.ui.theme.formatFileSize
import com.example.ui.viewmodel.StudioDraftEditorState

@Composable
fun PublishingStudioScreen(
    studioState: StudioDraftEditorState,
    validation: MediaValidationResult,
    readiness: ReadinessReport,
    drafts: List<PostDraft>,
    mediaFiles: List<MediaFileItem> = emptyList(),
    publishingResults: List<PublishingResult>,
    onUpdateState: ((StudioDraftEditorState) -> StudioDraftEditorState) -> Unit,
    onTogglePlatform: (SocialPlatform) -> Unit,
    onPickMedia: (Uri) -> Unit,
    onSelectLibraryItem: (MediaFileItem) -> Unit = {},
    onResetStudio: () -> Unit = {},
    onSaveDraft: () -> Unit,
    onPublishNow: () -> Unit,
    onScheduleDraft: (Long) -> Unit,
    onLoadDraft: (PostDraft) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onRetryResult: (PublishingResult) -> Unit,
    onOpenMediaLibrary: () -> Unit,
    onHaptic: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNoirGlass.current
    var previewTab by remember { mutableStateOf(SocialPlatform.TIKTOK) }
    var scheduleHours by remember { mutableStateOf(4L) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickMedia(uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studio_form_list"),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NoirSectionHeader(
                title = "Publishing Studio",
                subtitle = "Independent captions, official validation & per-platform tracking",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (studioState.editingDraftId != null || studioState.mediaUri != null || studioState.title.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onHaptic(); onResetStudio() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("studio_clear_button")
                            ) {
                                Text("Clear")
                            }
                        }
                        FilledTonalButton(
                            onClick = { onHaptic(); onOpenMediaLibrary() },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("studio_media_library_button")
                        ) {
                            Text("Library")
                        }
                    }
                }
            )
        }

        // Media Picker & Preview Card
        item {
            NoirGlassCard(
                modifier = Modifier.fillMaxWidth(),
                accentGlow = glass.tiktokAccent
            ) {
                Text(
                    text = "1. Select & Preview Media",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (studioState.mediaUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        if (studioState.mediaType == MediaKind.IMAGE) {
                            AsyncImage(
                                model = studioState.mediaUri,
                                contentDescription = "Selected media preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_studio_empty_1797092706076),
                                contentDescription = "Selected video preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusPill(
                                    text = "VIDEO • ${studioState.mediaDurationMs / 1000}s",
                                    tone = glass.tiktokAccent,
                                    icon = Icons.Rounded.VideoLibrary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${studioState.mediaMimeType ?: "media"} • ${formatFileSize(studioState.mediaSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    NoirBannerNotice(
                        title = "No Media Selected",
                        message = "Pick a photo/video from your device or attach an existing asset from your library below."
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilledTonalButton(
                        onClick = {
                            onHaptic()
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_pick_media_button")
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo / Video")
                    }
                }
                if (mediaFiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Quick Attach from Library",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(mediaFiles.take(5), key = { it.id }) { item ->
                            FilterChip(
                                selected = studioState.mediaUri == item.localUri,
                                onClick = { onHaptic(); onSelectLibraryItem(item) },
                                label = { Text(item.displayName.take(20)) }
                            )
                        }
                    }
                }
            }
        }

        // Target Platforms & Capability Check
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "2. Target Platforms",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val ttSelected = SocialPlatform.TIKTOK in studioState.targetPlatforms
                    val igSelected = SocialPlatform.INSTAGRAM in studioState.targetPlatforms

                    FilterChip(
                        selected = ttSelected,
                        onClick = { onHaptic(); onTogglePlatform(SocialPlatform.TIKTOK) },
                        label = { Text("TikTok") },
                        leadingIcon = { Checkbox(checked = ttSelected, onCheckedChange = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("toggle_tiktok_chip")
                    )
                    FilterChip(
                        selected = igSelected,
                        onClick = { onHaptic(); onTogglePlatform(SocialPlatform.INSTAGRAM) },
                        label = { Text("Instagram") },
                        leadingIcon = { Checkbox(checked = igSelected, onCheckedChange = null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("toggle_instagram_chip")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                if (SocialPlatform.TIKTOK in studioState.targetPlatforms && !readiness.capabilities.tiktokVideoPublish) {
                    Text(
                        text = "TikTok note: video.publish/video.upload scope is currently not granted. Publishing to TikTok will report Blocked (Missing Scope) independently without affecting Instagram.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.warningAccent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                if (SocialPlatform.INSTAGRAM in studioState.targetPlatforms && !readiness.capabilities.instagramContentPublish) {
                    Text(
                        text = "Instagram note: instagram_business_content_publish is not granted yet. Requires Business/Creator account & Meta App Review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.warningAccent
                    )
                }
            }
        }

        // Captions, Hashtags & Platform-Specific Controls
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "3. Captions & Platform Controls",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = studioState.title,
                    onValueChange = { valNext -> onUpdateState { it.copy(title = valNext) } },
                    label = { Text("Draft Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_title_input")
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (SocialPlatform.TIKTOK in studioState.targetPlatforms) {
                    OutlinedTextField(
                        value = studioState.captionTikTok,
                        onValueChange = { valNext -> onUpdateState { it.copy(captionTikTok = valNext) } },
                        label = { Text("TikTok Caption (${studioState.captionTikTok.length}/2200)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_tiktok_caption_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (SocialPlatform.INSTAGRAM in studioState.targetPlatforms) {
                    if (SocialPlatform.TIKTOK in studioState.targetPlatforms && studioState.captionTikTok.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    onHaptic()
                                    onUpdateState { it.copy(captionInstagram = it.captionTikTok) }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Copy TikTok Caption")
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    OutlinedTextField(
                        value = studioState.captionInstagram,
                        onValueChange = { valNext -> onUpdateState { it.copy(captionInstagram = valNext) } },
                        label = { Text("Instagram Caption (${studioState.captionInstagram.length}/2200)") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("studio_instagram_caption_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                OutlinedTextField(
                    value = studioState.hashtags,
                    onValueChange = { valNext -> onUpdateState { it.copy(hashtags = valNext) } },
                    label = { Text("Hashtags (e.g. #noir #studio)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_hashtags_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("#creatorstudio", "#behindthescenes", "#reels", "#fyp")) { tag ->
                        FilterChip(
                            selected = studioState.hashtags.contains(tag, ignoreCase = true),
                            onClick = {
                                onHaptic()
                                onUpdateState { cur ->
                                    val updated = if (cur.hashtags.contains(tag, ignoreCase = true)) {
                                        cur.hashtags.replace(tag, "").replace("  ", " ").trim()
                                    } else {
                                        "${cur.hashtags} $tag".trim()
                                    }
                                    cur.copy(hashtags = updated)
                                }
                            },
                            label = { Text(tag) }
                        )
                    }
                }

                if (SocialPlatform.TIKTOK in studioState.targetPlatforms) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("TikTok Privacy", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TikTokPrivacy.entries.forEach { privacy ->
                            FilterChip(
                                selected = studioState.tiktokPrivacy == privacy,
                                onClick = { onUpdateState { it.copy(tiktokPrivacy = privacy) } },
                                label = { Text(privacy.label) }
                            )
                        }
                    }
                    StudioToggleRow("Allow Comments", studioState.allowComments) { c ->
                        onUpdateState { it.copy(allowComments = c) }
                    }
                    StudioToggleRow("Allow Duet", studioState.allowDuet) { c ->
                        onUpdateState { it.copy(allowDuet = c) }
                    }
                    StudioToggleRow("Allow Stitch", studioState.allowStitch) { c ->
                        onUpdateState { it.copy(allowStitch = c) }
                    }
                }

                if (SocialPlatform.INSTAGRAM in studioState.targetPlatforms) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Instagram Options", style = MaterialTheme.typography.labelLarge)
                    StudioToggleRow("Publish Video as Reel", studioState.publishAsReel) { c ->
                        onUpdateState { it.copy(publishAsReel = c) }
                    }
                    StudioToggleRow("Share Reel to Main Feed", studioState.shareToFeed) { c ->
                        onUpdateState { it.copy(shareToFeed = c) }
                    }
                }
            }
        }

        // Platform Preview & Media Validation Card
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("4. Platform Preview", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SocialPlatform.entries.forEach { p ->
                            FilterChip(
                                selected = previewTab == p,
                                onClick = { previewTab = p },
                                label = { Text(p.displayName) }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                PlatformBadge(platform = previewTab)
                Spacer(modifier = Modifier.height(8.dp))
                val previewCaption = if (previewTab == SocialPlatform.TIKTOK) {
                    "${studioState.captionTikTok} ${studioState.hashtags}".trim()
                } else {
                    "${studioState.captionInstagram} ${studioState.hashtags}".trim()
                }
                Text(
                    text = previewCaption.ifBlank { "Your ${previewTab.displayName} caption preview appears here." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (validation.errors.isNotEmpty() || validation.warnings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    validation.errors.forEach { err ->
                        Text("• $err", style = MaterialTheme.typography.bodySmall, color = glass.errorAccent)
                    }
                    validation.warnings.forEach { warn ->
                        Text("• $warn", style = MaterialTheme.typography.bodySmall, color = glass.warningAccent)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("Schedule Window", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(4L to "+4h", 24L to "Tomorrow", 72L to "+3 Days").forEach { (hours, label) ->
                        FilterChip(
                            selected = scheduleHours == hours,
                            onClick = { onHaptic(); scheduleHours = hours },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onHaptic(); onSaveDraft() },
                        enabled = !studioState.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_draft_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Draft")
                    }
                    FilledTonalButton(
                        onClick = { onHaptic(); onScheduleDraft(scheduleHours) },
                        enabled = !studioState.isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("schedule_draft_button")
                    ) {
                        Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Schedule")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onHaptic(); onPublishNow() },
                    enabled = !studioState.isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("publish_now_button")
                ) {
                    if (studioState.isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publish to Selected Platforms")
                    }
                }
            }
        }

        // Independent Per-Platform Publishing Results & Recovery
        if (publishingResults.isNotEmpty()) {
            item {
                NoirSectionHeader(
                    title = "Publishing Operations",
                    subtitle = "Independent status & failure recovery per platform"
                )
            }
            items(publishingResults.take(8), key = { it.id }) { res ->
                val tone = when (res.statusEnum()) {
                    ResultStatus.PUBLISHED -> glass.successAccent
                    ResultStatus.FAILED, ResultStatus.BLOCKED_MISSING_SCOPE -> glass.errorAccent
                    else -> glass.warningAccent
                }
                NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(platform = res.platformEnum())
                        StatusPill(text = res.statusEnum().label, tone = tone)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (res.progressPercent.toFloat() / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!res.errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = res.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (res.statusEnum() == ResultStatus.FAILED || res.statusEnum() == ResultStatus.BLOCKED_MISSING_SCOPE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onHaptic(); onRetryResult(res) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Retry ${res.platformEnum().displayName}")
                        }
                    }
                }
            }
        }

        // Saved Drafts
        if (drafts.isNotEmpty()) {
            item {
                NoirSectionHeader(
                    title = "Saved Drafts",
                    subtitle = "Tap to resume editing in Publishing Studio"
                )
            }
            items(drafts, key = { it.id }) { draft ->
                NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(draft.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${draft.statusEnum().label} • ${draft.targetPlatforms.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { onHaptic(); onLoadDraft(draft) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Load")
                        }
                        IconButton(onClick = { onHaptic(); onDeleteDraft(draft.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete draft")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
