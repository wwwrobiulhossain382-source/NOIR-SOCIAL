package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.local.AppPreferencesDataStore
import com.example.data.repository.NoirFirestoreRepository
import com.example.data.repository.SocialIntegrationRepository
import com.example.domain.model.SocialPlatform
import com.example.ui.theme.LocalNoirGlass
import com.example.ui.theme.NoirBannerNotice
import com.example.ui.theme.NoirSocialTheme
import com.example.ui.theme.StatusPill
import com.example.ui.theme.rememberNoirHaptic
import com.example.ui.viewmodel.NoirMainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.firestore.FirebaseFirestore

object NoirRoutes {
    const val HOME = "home"
    const val PUBLISH = "publish"
    const val INBOX = "inbox"
    const val ANALYTICS = "analytics"
    const val PROFILE = "profile"

    const val MEDIA_LIBRARY = "media_library"
    const val CALENDAR = "calendar"
    const val ENGAGEMENT = "engagement"
    const val NOTIFICATIONS = "notifications"
    const val API_SETUP = "api_setup"
    const val ACCOUNT_TIKTOK = "account_tiktok"
    const val ACCOUNT_INSTAGRAM = "account_instagram"
    const val SETTINGS = "settings"
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    BottomNavTab(NoirRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(NoirRoutes.PUBLISH, "Publish", Icons.Rounded.AddBox, Icons.Outlined.AddBox, "nav_publish"),
    BottomNavTab(NoirRoutes.INBOX, "Inbox", Icons.Rounded.Inbox, Icons.Outlined.Inbox, "nav_inbox"),
    BottomNavTab(NoirRoutes.ANALYTICS, "Analytics", Icons.Rounded.Analytics, Icons.Outlined.Analytics, "nav_analytics"),
    BottomNavTab(NoirRoutes.PROFILE, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun NoirAppShell(
    currentUserId: String,
    isDemoMode: Boolean = false,
    userEmail: String,
    userDisplayName: String,
    incomingOAuthUri: Uri?,
    onOAuthUriConsumed: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current

    val viewModel: NoirMainViewModel = viewModel(
        key = "${currentUserId}_$isDemoMode",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val prefsStore = AppPreferencesDataStore(app)
                if (isDemoMode) {
                    NoirMainViewModel(
                        currentUserId = currentUserId,
                        isDemoMode = true,
                        firestoreRepo = null,
                        integrationRepo = null,
                        prefsStore = prefsStore
                    )
                } else {
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    val firestoreRepo = NoirFirestoreRepository(db)
                    val integrationRepo = SocialIntegrationRepository(firestoreRepo)
                    NoirMainViewModel(
                        currentUserId = currentUserId,
                        isDemoMode = false,
                        firestoreRepo = firestoreRepo,
                        integrationRepo = integrationRepo,
                        prefsStore = prefsStore
                    )
                }
            }
        }
    )

    LaunchedEffect(incomingOAuthUri) {
        if (incomingOAuthUri != null) {
            viewModel.handleIncomingOAuthUri(incomingOAuthUri)
            onOAuthUriConsumed()
        }
    }

    val localPrefs by viewModel.localPreferences.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val accountsState by viewModel.connectedAccounts.collectAsStateWithLifecycle()
    val tokensState by viewModel.oauthTokens.collectAsStateWithLifecycle()
    val permissionsState by viewModel.permissions.collectAsStateWithLifecycle()
    val postsState by viewModel.posts.collectAsStateWithLifecycle()
    val draftsState by viewModel.drafts.collectAsStateWithLifecycle()
    val resultsState by viewModel.publishingResults.collectAsStateWithLifecycle()
    val commentsState by viewModel.comments.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversations.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val analyticsState by viewModel.analyticsSnapshots.collectAsStateWithLifecycle()
    val mediaState by viewModel.mediaFiles.collectAsStateWithLifecycle()
    val scheduledState by viewModel.scheduledPosts.collectAsStateWithLifecycle()
    val readiness by viewModel.readinessReport.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val bannerFeedback by viewModel.bannerFeedback.collectAsStateWithLifecycle()
    val selectedPeriod by viewModel.selectedAnalyticsPeriod.collectAsStateWithLifecycle()

    NoirSocialTheme(themePreference = localPrefs.themePreference) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        val isTopLevelTab = mainTabs.any { it.route == currentRoute }
        val onHaptic = rememberNoirHaptic(localPrefs.hapticsEnabled)

        fun navigateTopTab(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        val accounts = (accountsState as? UiState.Success)?.data ?: emptyList()
        val tokens = (tokensState as? UiState.Success)?.data ?: emptyList()
        val permissions = (permissionsState as? UiState.Success)?.data ?: emptyList()
        val posts = (postsState as? UiState.Success)?.data ?: emptyList()
        val drafts = (draftsState as? UiState.Success)?.data ?: emptyList()
        val results = (resultsState as? UiState.Success)?.data ?: emptyList()
        val comments = (commentsState as? UiState.Success)?.data ?: emptyList()
        val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
        val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
        val snapshots = (analyticsState as? UiState.Success)?.data ?: emptyList()
        val mediaFiles = (mediaState as? UiState.Success)?.data ?: emptyList()
        val scheduledPosts = (scheduledState as? UiState.Success)?.data ?: emptyList()
        val userProfile = (profileState as? UiState.Success)?.data

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useNavRail = maxWidth >= 680.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail && isTopLevelTab) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                        containerColor = LocalNoirGlass.current.glassSurface
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    onHaptic()
                                    navigateTopTab(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (!useNavRail && isTopLevelTab) {
                            NavigationBar(
                                containerColor = LocalNoirGlass.current.glassSurface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                mainTabs.forEach { tab ->
                                    val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            onHaptic()
                                            navigateTopTab(tab.route)
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                        ) {
                            if (isDemoMode) {
                                Surface(
                                    color = LocalNoirGlass.current.glassElevated,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 6.dp)
                                        .testTag("demo_mode_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(
                                            text = "DEMO MODE • No Login",
                                            tone = LocalNoirGlass.current.warningAccent
                                        )
                                        TextButton(
                                            onClick = onSignOut,
                                            modifier = Modifier.testTag("exit_demo_mode_button")
                                        ) {
                                            Text("Sign In")
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = bannerFeedback != null,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                bannerFeedback?.let { fb ->
                                    Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                                        NoirBannerNotice(
                                            title = fb.title,
                                            message = fb.message,
                                            isError = fb.isError,
                                            isSuccess = fb.isSuccess
                                        )
                                        IconButton(
                                            onClick = { viewModel.clearFeedback() },
                                            modifier = Modifier.align(Alignment.TopEnd)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss")
                                        }
                                    }
                                }
                            }

                            if (accountsState is UiState.Loading && isTopLevelTab) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            if (accountsState is UiState.Error) {
                                Box(modifier = Modifier.padding(16.dp)) {
                                    NoirBannerNotice(
                                        title = "Workspace Sync Error",
                                        message = (accountsState as UiState.Error).message,
                                        isError = true
                                    )
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = NoirRoutes.HOME,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(NoirRoutes.HOME) {
                                    HomeDashboardScreen(
                                        displayName = userProfile?.displayName ?: userDisplayName,
                                        isDemoMode = isDemoMode,
                                        accounts = accounts,
                                        drafts = drafts,
                                        publishingResults = results,
                                        notifications = notifications,
                                        unreadMessagesCount = conversations.sumOf { it.unreadCount.toInt() },
                                        pendingCommentsCount = comments.count { !it.replied },
                                        scheduledCount = scheduledPosts.count { it.status == "SCHEDULED" },
                                        readiness = readiness,
                                        onNavigate = { route ->
                                            if (mainTabs.any { it.route == route }) navigateTopTab(route)
                                            else navController.navigate(route)
                                        },
                                        onHaptic = onHaptic
                                    )
                                }

                                composable(NoirRoutes.PUBLISH) {
                                    PublishingStudioScreen(
                                        studioState = studioState,
                                        validation = viewModel.validateStudioMedia(),
                                        readiness = readiness,
                                        drafts = drafts,
                                        mediaFiles = mediaFiles,
                                        publishingResults = results,
                                        onUpdateState = viewModel::updateStudioState,
                                        onTogglePlatform = viewModel::toggleStudioPlatform,
                                        onPickMedia = { uri ->
                                            viewModel.importMediaUri(context, uri, attachToStudio = true)
                                        },
                                        onSelectLibraryItem = viewModel::reuseMediaInStudio,
                                        onResetStudio = viewModel::resetStudioDraft,
                                        onSaveDraft = viewModel::saveStudioDraft,
                                        onPublishNow = viewModel::publishFromStudio,
                                        onScheduleDraft = viewModel::scheduleStudioDraft,
                                        onLoadDraft = viewModel::loadDraftIntoStudio,
                                        onDeleteDraft = viewModel::deleteDraft,
                                        onRetryResult = viewModel::retryPublishingResult,
                                        onOpenMediaLibrary = { navController.navigate(NoirRoutes.MEDIA_LIBRARY) },
                                        onHaptic = onHaptic
                                    )
                                }

                                composable(NoirRoutes.INBOX) {
                                    UnifiedInboxScreen(
                                        conversations = conversations,
                                        capabilities = readiness.capabilities,
                                        onSendReply = viewModel::sendInstagramDmReply,
                                        onOpenApiSetup = { navController.navigate(NoirRoutes.API_SETUP) },
                                        onOpenEngagement = { navController.navigate(NoirRoutes.ENGAGEMENT) }
                                    )
                                }

                                composable(NoirRoutes.ANALYTICS) {
                                    AnalyticsDashboardScreen(
                                        selectedPeriod = selectedPeriod,
                                        accounts = accounts,
                                        snapshots = snapshots,
                                        posts = posts,
                                        capabilities = readiness.capabilities,
                                        onSelectPeriod = viewModel::selectAnalyticsPeriod,
                                        onOpenCalendar = { navController.navigate(NoirRoutes.CALENDAR) },
                                        onOpenApiSetup = { navController.navigate(NoirRoutes.API_SETUP) }
                                    )
                                }

                                composable(NoirRoutes.PROFILE) {
                                    ProfileAndAccountsScreen(
                                        userProfile = userProfile,
                                        userEmail = userEmail,
                                        isDemoMode = isDemoMode,
                                        accounts = accounts,
                                        readiness = readiness,
                                        onOpenTikTok = { navController.navigate(NoirRoutes.ACCOUNT_TIKTOK) },
                                        onOpenInstagram = { navController.navigate(NoirRoutes.ACCOUNT_INSTAGRAM) },
                                        onOpenApiSetup = { navController.navigate(NoirRoutes.API_SETUP) },
                                        onOpenSettings = { navController.navigate(NoirRoutes.SETTINGS) },
                                        onSignOut = onSignOut
                                    )
                                }

                                composable(NoirRoutes.MEDIA_LIBRARY) {
                                    MediaLibraryScreen(
                                        mediaFiles = mediaFiles,
                                        onBack = { navController.popBackStack() },
                                        onImportMedia = { uri ->
                                            viewModel.importMediaUri(context, uri, attachToStudio = false)
                                        },
                                        onReuseInStudio = { item ->
                                            viewModel.reuseMediaInStudio(item)
                                            navigateTopTab(NoirRoutes.PUBLISH)
                                        },
                                        onDeleteMedia = viewModel::deleteMediaItem
                                    )
                                }

                                composable(NoirRoutes.CALENDAR) {
                                    ContentCalendarScreen(
                                        scheduledPosts = scheduledPosts,
                                        onBack = { navController.popBackStack() },
                                        onCancelScheduled = viewModel::cancelScheduledPost,
                                        onOpenStudio = { navigateTopTab(NoirRoutes.PUBLISH) }
                                    )
                                }

                                composable(NoirRoutes.ENGAGEMENT) {
                                    EngagementManagerScreen(
                                        posts = posts,
                                        comments = comments,
                                        capabilities = readiness.capabilities,
                                        onBack = { navController.popBackStack() },
                                        onReplyComment = viewModel::replyToComment
                                    )
                                }

                                composable(NoirRoutes.NOTIFICATIONS) {
                                    NotificationsScreen(
                                        notifications = notifications,
                                        onBack = { navController.popBackStack() },
                                        onMarkRead = viewModel::markNotificationRead,
                                        onNavigateRoute = { route -> navController.navigate(route) }
                                    )
                                }

                                composable(NoirRoutes.API_SETUP) {
                                    GuidedApiSetupScreen(
                                        readiness = readiness,
                                        permissions = permissions,
                                        onBack = { navController.popBackStack() },
                                        onSaveConfig = viewModel::saveDeveloperApiConfig,
                                        onCheckBackend = viewModel::checkBackendHealth,
                                        onStartOAuth = { platform -> viewModel.startOAuthFlow(context, platform) }
                                    )
                                }

                                composable(NoirRoutes.ACCOUNT_TIKTOK) {
                                    PlatformIntegrationScreen(
                                        platform = SocialPlatform.TIKTOK,
                                        account = accounts.firstOrNull { it.platformEnum() == SocialPlatform.TIKTOK },
                                        tokenRecord = tokens.firstOrNull { it.platformEnum() == SocialPlatform.TIKTOK },
                                        permissions = permissions,
                                        posts = posts,
                                        oauthReady = readiness.tiktokOAuthReady,
                                        onBack = { navController.popBackStack() },
                                        onStartOAuth = { viewModel.startOAuthFlow(context, SocialPlatform.TIKTOK) },
                                        onSyncNow = { viewModel.syncPlatform(SocialPlatform.TIKTOK) },
                                        onDisconnect = { viewModel.disconnectPlatform(SocialPlatform.TIKTOK) },
                                        onOpenApiSetup = { navController.navigate(NoirRoutes.API_SETUP) }
                                    )
                                }

                                composable(NoirRoutes.ACCOUNT_INSTAGRAM) {
                                    PlatformIntegrationScreen(
                                        platform = SocialPlatform.INSTAGRAM,
                                        account = accounts.firstOrNull { it.platformEnum() == SocialPlatform.INSTAGRAM },
                                        tokenRecord = tokens.firstOrNull { it.platformEnum() == SocialPlatform.INSTAGRAM },
                                        permissions = permissions,
                                        posts = posts,
                                        oauthReady = readiness.instagramOAuthReady,
                                        onBack = { navController.popBackStack() },
                                        onStartOAuth = { viewModel.startOAuthFlow(context, SocialPlatform.INSTAGRAM) },
                                        onSyncNow = { viewModel.syncPlatform(SocialPlatform.INSTAGRAM) },
                                        onDisconnect = { viewModel.disconnectPlatform(SocialPlatform.INSTAGRAM) },
                                        onOpenApiSetup = { navController.navigate(NoirRoutes.API_SETUP) }
                                    )
                                }

                                composable(NoirRoutes.SETTINGS) {
                                    ApplicationSettingsScreen(
                                        prefs = localPrefs,
                                        userProfile = userProfile,
                                        isDemoMode = isDemoMode,
                                        onBack = { navController.popBackStack() },
                                        onSelectTheme = viewModel::setThemePreference,
                                        onSaveSettings = viewModel::updateSettings,
                                        onSignOut = onSignOut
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
