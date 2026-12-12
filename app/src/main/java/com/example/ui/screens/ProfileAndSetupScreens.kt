package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.example.data.local.LocalAppPreferences
import com.example.data.oauth.OAuthManager
import com.example.domain.model.AppNotification
import com.example.domain.model.CheckState
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.PermissionStatus
import com.example.domain.model.PlatformPermission
import com.example.domain.model.ReadinessReport
import com.example.domain.model.SocialPlatform
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfile
import com.example.ui.theme.LocalNoirGlass
import com.example.ui.theme.NoirBannerNotice
import com.example.ui.theme.NoirGlassCard
import com.example.ui.theme.NoirSectionHeader
import com.example.ui.theme.PlatformBadge
import com.example.ui.theme.StatusPill

@Composable
fun ProfileAndAccountsScreen(
    userProfile: UserProfile?,
    userEmail: String,
    isDemoMode: Boolean = false,
    accounts: List<ConnectedAccount>,
    readiness: ReadinessReport,
    onOpenTikTok: () -> Unit,
    onOpenInstagram: () -> Unit,
    onOpenApiSetup: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val glass = LocalNoirGlass.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth(), accentGlow = glass.tiktokAccent) {
                Text(
                    text = userProfile?.displayName ?: "Noir Creator",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = userProfile?.email?.ifBlank { userEmail } ?: userEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenApiSetup,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_api_setup_button")
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("API Readiness")
                    }
                    FilledTonalButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("profile_settings_button")
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Settings")
                    }
                }
            }
        }

        item {
            NoirSectionHeader(
                title = "Connected Social Accounts",
                subtitle = "Manage OAuth connections & disconnect safely"
            )
        }

        items(accounts, key = { it.id }) { acct ->
            val platform = acct.platformEnum()
            NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformBadge(platform = platform)
                    StatusPill(
                        text = acct.statusEnum().label,
                        tone = if (acct.statusEnum().name == "CONNECTED") glass.successAccent else glass.warningAccent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (acct.handle.isNotBlank()) "@${acct.handle}" else acct.displayName,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = { if (platform == SocialPlatform.TIKTOK) onOpenTikTok() else onOpenInstagram() },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Manage ${platform.displayName}")
                }
            }
        }

        item {
            NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isDemoMode) "Demo Mode Sandbox" else "Session Security",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isDemoMode) {
                        "Exploring Noir Social without an account login using local in-memory data. Exit Demo Mode to sign in with Google and enable Cloud Firestore + live OAuth."
                    } else {
                        "Signed in with Google via Jetpack Credential Manager. Signing out clears credential state and closes Firestore listeners cleanly."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDemoMode) glass.tiktokAccent else glass.errorAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isDemoMode) "Exit Demo Mode & Sign In" else "Sign Out")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidedApiSetupScreen(
    readiness: ReadinessReport,
    permissions: List<PlatformPermission>,
    onBack: () -> Unit,
    onSaveConfig: (tiktokClientKey: String, instagramAppId: String, backendUrl: String) -> Unit,
    onCheckBackend: () -> Unit,
    onStartOAuth: (SocialPlatform) -> Unit
) {
    val context = LocalContext.current
    val glass = LocalNoirGlass.current

    var ttKeyInput by remember(readiness.config.tiktokClientKey) { mutableStateOf(readiness.config.tiktokClientKey) }
    var igAppIdInput by remember(readiness.config.instagramAppId) { mutableStateOf(readiness.config.instagramAppId) }
    var backendUrlInput by remember(readiness.config.backendBaseUrl) { mutableStateOf(readiness.config.backendBaseUrl) }

    fun copyToClipboard(label: String, value: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API Setup & Permissions") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("api_setup_back_button")) {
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
                    title = "Security Boundary Enforced",
                    message = "Enter only public client identifiers (TikTok Client Key, Instagram App ID) and your HTTPS backend URL here. Keep Client Secrets exclusively on your server."
                )
            }

            // Automated Readiness Scan
            item {
                NoirGlassCard(modifier = Modifier.fillMaxWidth(), accentGlow = glass.tiktokAccent) {
                    Text("Automated Configuration Scanner", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    readiness.checkItems.forEach { chk ->
                        val tone = when (chk.state) {
                            CheckState.CONFIGURED -> glass.successAccent
                            CheckState.ACTION_REQUIRED -> glass.warningAccent
                            CheckState.MISSING -> glass.errorAccent
                        }
                        Column(modifier = Modifier.padding(vertical = 5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(chk.title, style = MaterialTheme.typography.titleSmall)
                                StatusPill(text = chk.state.name, tone = tone)
                            }
                            Text(
                                text = "${chk.detail} — ${chk.actionHint}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Public Developer Credentials + HTTPS Backend Form
            item {
                NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Developer Configuration", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = ttKeyInput,
                        onValueChange = { ttKeyInput = it },
                        label = { Text("TikTok Client Key (Public)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tiktok_client_key_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = igAppIdInput,
                        onValueChange = { igAppIdInput = it },
                        label = { Text("Instagram App ID (Public)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("instagram_app_id_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = backendUrlInput,
                        onValueChange = { backendUrlInput = it },
                        label = { Text("HTTPS Backend Base URL (https://...)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("backend_url_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Backend Status: ${readiness.backendStatusMessage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (readiness.backendReachable == true) glass.successAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onSaveConfig(ttKeyInput, igAppIdInput, backendUrlInput) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_api_config_button")
                        ) {
                            Text("Save & Validate")
                        }
                        FilledTonalButton(
                            onClick = onCheckBackend,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Test Health")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onStartOAuth(SocialPlatform.TIKTOK) },
                            enabled = readiness.tiktokOAuthReady,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Connect TikTok")
                        }
                        OutlinedButton(
                            onClick = { onStartOAuth(SocialPlatform.INSTAGRAM) },
                            enabled = readiness.instagramOAuthReady,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Connect Instagram")
                        }
                    }
                }
            }

            // Copy-Ready OAuth Callback URLs
            item {
                NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Generated OAuth Callback URLs", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    CallbackCopyRow("TikTok App Deep Link", readiness.tiktokCallbackAppUri) {
                        copyToClipboard("TikTok Callback", readiness.tiktokCallbackAppUri)
                    }
                    CallbackCopyRow("TikTok HTTPS Backend", readiness.tiktokCallbackHttpsUri) {
                        copyToClipboard("TikTok HTTPS Callback", readiness.tiktokCallbackHttpsUri)
                    }
                    CallbackCopyRow("Instagram App Deep Link", readiness.instagramCallbackAppUri) {
                        copyToClipboard("Instagram Callback", readiness.instagramCallbackAppUri)
                    }
                    CallbackCopyRow("Instagram HTTPS Backend", readiness.instagramCallbackHttpsUri) {
                        copyToClipboard("Instagram HTTPS Callback", readiness.instagramCallbackHttpsUri)
                    }
                }
            }

            // Copy-Ready App Review Descriptions & Developer Portal Guides
            items(readiness.reviewGuides, key = { it.platform.name }) { guide ->
                NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(platform = guide.platform)
                        FilledTonalButton(
                            onClick = { OAuthManager.launchBrowserUri(context, Uri.parse(guide.portalUrl)) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Portal")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Copy-Ready App Review Description", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = guide.appSummaryCopy,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { copyToClipboard("${guide.platform.displayName} Description", guide.appSummaryCopy) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy App Description")
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Scope Justifications", style = MaterialTheme.typography.titleSmall)
                    guide.scopeJustifications.forEach { (scope, justification) ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(scope, style = MaterialTheme.typography.labelMedium, color = glass.tiktokAccent)
                        Text(justification, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Developer Portal Checklist", style = MaterialTheme.typography.titleSmall)
                    guide.setupSteps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            // Full Permission Matrix
            item {
                NoirSectionHeader(
                    title = "Permission Matrix",
                    subtitle = "${permissions.count { it.statusEnum() == PermissionStatus.GRANTED }}/${permissions.size} capabilities active"
                )
            }
            items(permissions, key = { it.id }) { perm ->
                NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlatformBadge(platform = perm.platformEnum())
                        StatusPill(
                            text = perm.statusEnum().label,
                            tone = when (perm.statusEnum()) {
                                PermissionStatus.GRANTED -> glass.successAccent
                                PermissionStatus.PENDING_REVIEW -> glass.warningAccent
                                PermissionStatus.EXPIRED, PermissionStatus.UNAVAILABLE -> glass.errorAccent
                                PermissionStatus.MISSING -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(perm.scopeName, style = MaterialTheme.typography.labelMedium)
                    Text(perm.capabilityName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = perm.rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CallbackCopyRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onCopy) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $label")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit,
    onNavigateRoute: (String) -> Unit
) {
    val glass = LocalNoirGlass.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notifications_back_button")) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (notifications.isEmpty()) {
                item {
                    NoirBannerNotice(
                        title = "All Clear",
                        message = "Permission changes, webhook updates, and publishing alerts appear here.",
                        isSuccess = true
                    )
                }
            } else {
                items(notifications, key = { it.id }) { notif ->
                    NoirGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                text = notif.categoryEnum().label,
                                tone = if (notif.read) MaterialTheme.colorScheme.onSurfaceVariant else glass.tiktokAccent
                            )
                            if (!notif.read) {
                                IconButton(onClick = { onMarkRead(notif.id) }) {
                                    Icon(Icons.Rounded.MarkEmailRead, contentDescription = "Mark read")
                                }
                            } else {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = "Read",
                                    tint = glass.successAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(notif.title, style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = notif.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!notif.actionRoute.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FilledTonalButton(
                                onClick = {
                                    onMarkRead(notif.id)
                                    onNavigateRoute(notif.actionRoute)
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Open")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApplicationSettingsScreen(
    prefs: LocalAppPreferences,
    userProfile: UserProfile?,
    isDemoMode: Boolean = false,
    onBack: () -> Unit,
    onSelectTheme: (ThemePreference) -> Unit,
    onSaveSettings: (notificationsEnabled: Boolean, hapticsEnabled: Boolean, analyticsWindowDays: Long) -> Unit,
    onSignOut: () -> Unit
) {
    val glass = LocalNoirGlass.current
    var notifEnabled by remember(prefs.notificationsEnabled) { mutableStateOf(prefs.notificationsEnabled) }
    var hapticsEnabled by remember(prefs.hapticsEnabled) { mutableStateOf(prefs.hapticsEnabled) }
    var windowDays by remember(userProfile?.analyticsWindowDays) {
        mutableStateOf(userProfile?.analyticsWindowDays ?: 30L)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Application Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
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
                NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Appearance Theme", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themePreference == mode,
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Preferences & Haptics", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("In-App Notifications", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = notifEnabled,
                            onCheckedChange = {
                                notifEnabled = it
                                onSaveSettings(it, hapticsEnabled, windowDays)
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Haptic Feedback", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = {
                                hapticsEnabled = it
                                onSaveSettings(notifEnabled, it, windowDays)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Default Analytics Window", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7L, 30L, 90L).forEach { days ->
                            FilterChip(
                                selected = windowDays == days,
                                onClick = {
                                    windowDays = days
                                    onSaveSettings(notifEnabled, hapticsEnabled, days)
                                },
                                label = { Text("${days}d") }
                            )
                        }
                    }
                }
            }

            item {
                NoirGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isDemoMode) "Demo Workspace" else "Account & Security",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isDemoMode) glass.tiktokAccent else glass.errorAccent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isDemoMode) "Exit Demo Mode & Sign In" else "Sign Out of Noir Social")
                    }
                }
            }
        }
    }
}
