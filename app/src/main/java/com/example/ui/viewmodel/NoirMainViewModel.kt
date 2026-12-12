package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.demo.DemoDataFixtures
import com.example.data.local.AppPreferencesDataStore
import com.example.data.local.LocalAppPreferences
import com.example.data.oauth.ApiReadinessEngine
import com.example.data.oauth.OAuthCallbackResult
import com.example.data.oauth.OAuthManager
import com.example.data.repository.MediaValidationResult
import com.example.data.repository.MediaValidator
import com.example.data.repository.NoirFirestoreRepository
import com.example.data.repository.SocialIntegrationRepository
import com.example.domain.model.AccountType
import com.example.domain.model.AnalyticsPeriod
import com.example.domain.model.AnalyticsSnapshot
import com.example.domain.model.AppNotification
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.DraftStatus
import com.example.domain.model.ExecutionMode
import com.example.domain.model.InboxConversation
import com.example.domain.model.MediaFileItem
import com.example.domain.model.MediaKind
import com.example.domain.model.NotificationCategory
import com.example.domain.model.OAuthTokenRecord
import com.example.domain.model.PermissionStatus
import com.example.domain.model.PlatformPermission
import com.example.domain.model.PostDraft
import com.example.domain.model.PublishingJob
import com.example.domain.model.PublishingResult
import com.example.domain.model.ReadinessReport
import com.example.domain.model.ResultStatus
import com.example.domain.model.ScheduledPost
import com.example.domain.model.ScheduledStatus
import com.example.domain.model.SocialComment
import com.example.domain.model.SocialPlatform
import com.example.domain.model.SocialPost
import com.example.domain.model.ThemePreference
import com.example.domain.model.TikTokPrivacy
import com.example.domain.model.TokenState
import com.example.domain.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class StudioDraftEditorState(
    val editingDraftId: String? = null,
    val title: String = "",
    val captionTikTok: String = "",
    val captionInstagram: String = "",
    val hashtags: String = "",
    val targetPlatforms: Set<SocialPlatform> = setOf(SocialPlatform.TIKTOK, SocialPlatform.INSTAGRAM),
    val mediaUri: String? = null,
    val mediaType: MediaKind = MediaKind.NONE,
    val mediaMimeType: String? = null,
    val mediaDurationMs: Long = 0L,
    val mediaSizeBytes: Long = 0L,
    val tiktokPrivacy: TikTokPrivacy = TikTokPrivacy.SELF_ONLY,
    val allowComments: Boolean = true,
    val allowDuet: Boolean = true,
    val allowStitch: Boolean = true,
    val shareToFeed: Boolean = true,
    val publishAsReel: Boolean = true,
    val isBusy: Boolean = false
)

data class BannerFeedback(
    val title: String,
    val message: String,
    val isError: Boolean = false,
    val isSuccess: Boolean = false
)

class NoirMainViewModel(
    val currentUserId: String,
    val isDemoMode: Boolean,
    private val firestoreRepo: NoirFirestoreRepository?,
    private val integrationRepo: SocialIntegrationRepository?,
    private val prefsStore: AppPreferencesDataStore
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> {
        return this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error ($label)", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )
    }

    private fun <T> MutableStateFlow<T>.toDemoUiState(): StateFlow<UiState<T>> {
        return this.map<T, UiState<T>> { UiState.Success(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Success(this.value)
            )
    }

    // Local in-memory sandbox flows (never touch Firestore when isDemoMode == true)
    private val demoProfile = MutableStateFlow(DemoDataFixtures.userProfile())
    private val demoAccounts = MutableStateFlow(DemoDataFixtures.connectedAccounts())
    private val demoTokens = MutableStateFlow(DemoDataFixtures.oauthTokens())
    private val demoPermissions = MutableStateFlow(DemoDataFixtures.permissions())
    private val demoPosts = MutableStateFlow(DemoDataFixtures.posts())
    private val demoDrafts = MutableStateFlow(DemoDataFixtures.drafts())
    private val demoJobs = MutableStateFlow(DemoDataFixtures.publishingJobs())
    private val demoResults = MutableStateFlow(DemoDataFixtures.publishingResults())
    private val demoComments = MutableStateFlow(DemoDataFixtures.comments())
    private val demoConversations = MutableStateFlow(DemoDataFixtures.conversations())
    private val demoNotifications = MutableStateFlow(DemoDataFixtures.notifications())
    private val demoAnalytics = MutableStateFlow(DemoDataFixtures.analyticsSnapshots())
    private val demoMediaFiles = MutableStateFlow(DemoDataFixtures.mediaFiles())
    private val demoScheduledPosts = MutableStateFlow(DemoDataFixtures.scheduledPosts())

    val localPreferences: StateFlow<LocalAppPreferences> = prefsStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = LocalAppPreferences()
        )

    val userProfile: StateFlow<UiState<UserProfile?>> = if (isDemoMode || firestoreRepo == null) {
        demoProfile.map<UserProfile, UiState<UserProfile?>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(demoProfile.value))
    } else {
        firestoreRepo.observeUserProfile(currentUserId).toUiState("profile")
    }

    val connectedAccounts: StateFlow<UiState<List<ConnectedAccount>>> = if (isDemoMode || firestoreRepo == null) {
        demoAccounts.toDemoUiState()
    } else {
        firestoreRepo.observeConnectedAccounts(currentUserId).toUiState("connected_accounts")
    }

    val oauthTokens: StateFlow<UiState<List<OAuthTokenRecord>>> = if (isDemoMode || firestoreRepo == null) {
        demoTokens.toDemoUiState()
    } else {
        firestoreRepo.observeOAuthTokens(currentUserId).toUiState("oauth_tokens")
    }

    val permissions: StateFlow<UiState<List<PlatformPermission>>> = if (isDemoMode || firestoreRepo == null) {
        demoPermissions.toDemoUiState()
    } else {
        firestoreRepo.observePermissions(currentUserId).toUiState("permissions")
    }

    val posts: StateFlow<UiState<List<SocialPost>>> = if (isDemoMode || firestoreRepo == null) {
        demoPosts.toDemoUiState()
    } else {
        firestoreRepo.observePosts(currentUserId).toUiState("posts")
    }

    val drafts: StateFlow<UiState<List<PostDraft>>> = if (isDemoMode || firestoreRepo == null) {
        demoDrafts.toDemoUiState()
    } else {
        firestoreRepo.observeDrafts(currentUserId).toUiState("drafts")
    }

    val publishingJobs: StateFlow<UiState<List<PublishingJob>>> = if (isDemoMode || firestoreRepo == null) {
        demoJobs.toDemoUiState()
    } else {
        firestoreRepo.observePublishingJobs(currentUserId).toUiState("publishing_jobs")
    }

    val publishingResults: StateFlow<UiState<List<PublishingResult>>> = if (isDemoMode || firestoreRepo == null) {
        demoResults.toDemoUiState()
    } else {
        firestoreRepo.observePublishingResults(currentUserId).toUiState("publishing_results")
    }

    val comments: StateFlow<UiState<List<SocialComment>>> = if (isDemoMode || firestoreRepo == null) {
        demoComments.toDemoUiState()
    } else {
        firestoreRepo.observeComments(currentUserId).toUiState("comments")
    }

    val conversations: StateFlow<UiState<List<InboxConversation>>> = if (isDemoMode || firestoreRepo == null) {
        demoConversations.toDemoUiState()
    } else {
        firestoreRepo.observeConversations(currentUserId).toUiState("conversations")
    }

    val notifications: StateFlow<UiState<List<AppNotification>>> = if (isDemoMode || firestoreRepo == null) {
        demoNotifications.toDemoUiState()
    } else {
        firestoreRepo.observeNotifications(currentUserId).toUiState("notifications")
    }

    val analyticsSnapshots: StateFlow<UiState<List<AnalyticsSnapshot>>> = if (isDemoMode || firestoreRepo == null) {
        demoAnalytics.toDemoUiState()
    } else {
        firestoreRepo.observeAnalyticsSnapshots(currentUserId).toUiState("analytics")
    }

    val mediaFiles: StateFlow<UiState<List<MediaFileItem>>> = if (isDemoMode || firestoreRepo == null) {
        demoMediaFiles.toDemoUiState()
    } else {
        firestoreRepo.observeMediaFiles(currentUserId).toUiState("media_files")
    }

    val scheduledPosts: StateFlow<UiState<List<ScheduledPost>>> = if (isDemoMode || firestoreRepo == null) {
        demoScheduledPosts.toDemoUiState()
    } else {
        firestoreRepo.observeScheduledPosts(currentUserId).toUiState("scheduled_posts")
    }

    private val _backendReachable = MutableStateFlow<Boolean?>(if (isDemoMode) true else null)
    private val _backendStatusMessage = MutableStateFlow(
        if (isDemoMode) "Demo Sandbox Active (Local Simulation)" else "Not checked yet"
    )

    val readinessReport: StateFlow<ReadinessReport> = combine(
        localPreferences,
        connectedAccounts,
        permissions,
        _backendReachable,
        _backendStatusMessage
    ) { prefs, accountsState, permsState, reachable, backendMsg ->
        val accounts = (accountsState as? UiState.Success)?.data ?: emptyList()
        val perms = (permsState as? UiState.Success)?.data ?: emptyList()
        ApiReadinessEngine.evaluateReadiness(
            config = prefs.developerConfig,
            accounts = accounts,
            permissions = perms,
            backendReachable = reachable,
            backendStatusMessage = backendMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ApiReadinessEngine.evaluateReadiness(
            config = LocalAppPreferences().developerConfig,
            accounts = if (isDemoMode) demoAccounts.value else emptyList(),
            permissions = if (isDemoMode) demoPermissions.value else emptyList(),
            backendReachable = _backendReachable.value,
            backendStatusMessage = _backendStatusMessage.value
        )
    )

    private val _studioState = MutableStateFlow(StudioDraftEditorState())
    val studioState: StateFlow<StudioDraftEditorState> = _studioState.asStateFlow()

    private val _bannerFeedback = MutableStateFlow<BannerFeedback?>(null)
    val bannerFeedback: StateFlow<BannerFeedback?> = _bannerFeedback.asStateFlow()

    private val _selectedAnalyticsPeriod = MutableStateFlow(AnalyticsPeriod.DAILY)
    val selectedAnalyticsPeriod: StateFlow<AnalyticsPeriod> = _selectedAnalyticsPeriod.asStateFlow()

    init {
        if (!isDemoMode && firestoreRepo != null) {
            viewModelScope.launch {
                Firebase.auth.currentUser?.let { user ->
                    if (user.uid == currentUserId) {
                        firestoreRepo.bootstrapUserWorkspaceIfNeeded(user)
                    }
                }
            }
        }
    }

    fun clearFeedback() {
        _bannerFeedback.value = null
    }

    fun selectAnalyticsPeriod(period: AnalyticsPeriod) {
        _selectedAnalyticsPeriod.value = period
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch {
            prefsStore.setThemePreference(theme)
            if (isDemoMode) {
                demoProfile.update { it.copy(preferredTheme = theme.name) }
                return@launch
            }
            val current = (userProfile.value as? UiState.Success)?.data
            firestoreRepo?.updateUserSettings(
                uid = currentUserId,
                preferredTheme = theme,
                notificationsEnabled = current?.notificationsEnabled ?: localPreferences.value.notificationsEnabled,
                hapticsEnabled = current?.hapticsEnabled ?: localPreferences.value.hapticsEnabled,
                analyticsWindowDays = current?.analyticsWindowDays ?: 30L
            )
        }
    }

    fun updateSettings(notificationsEnabled: Boolean, hapticsEnabled: Boolean, analyticsWindowDays: Long) {
        viewModelScope.launch {
            prefsStore.setNotificationsEnabled(notificationsEnabled)
            prefsStore.setHapticsEnabled(hapticsEnabled)
            if (isDemoMode) {
                demoProfile.update {
                    it.copy(
                        notificationsEnabled = notificationsEnabled,
                        hapticsEnabled = hapticsEnabled,
                        analyticsWindowDays = analyticsWindowDays
                    )
                }
                _bannerFeedback.value = BannerFeedback(
                    title = "Settings Saved (Demo)",
                    message = "Theme, haptics, and analytics preferences updated locally.",
                    isSuccess = true
                )
                return@launch
            }
            val theme = localPreferences.value.themePreference
            val res = firestoreRepo?.updateUserSettings(
                uid = currentUserId,
                preferredTheme = theme,
                notificationsEnabled = notificationsEnabled,
                hapticsEnabled = hapticsEnabled,
                analyticsWindowDays = analyticsWindowDays
            )
            if (res?.isFailure == true) {
                _bannerFeedback.value = BannerFeedback(
                    title = "Settings Update Failed",
                    message = res.exceptionOrNull()?.localizedMessage ?: "Could not save settings.",
                    isError = true
                )
            }
        }
    }

    fun saveDeveloperApiConfig(
        tiktokClientKey: String,
        instagramAppId: String,
        backendBaseUrl: String
    ) {
        viewModelScope.launch {
            if (backendBaseUrl.isNotBlank() && !backendBaseUrl.trim().startsWith("https://")) {
                _bannerFeedback.value = BannerFeedback(
                    title = "HTTPS Required",
                    message = "Backend Proxy URL must start with https:// for secure OAuth token exchange.",
                    isError = true
                )
                return@launch
            }
            prefsStore.saveDeveloperConfig(tiktokClientKey, instagramAppId, backendBaseUrl)
            _bannerFeedback.value = BannerFeedback(
                title = "API Configuration Saved",
                message = "Readiness checklist updated. Verify backend connectivity or start OAuth authorization.",
                isSuccess = true
            )
            if (!isDemoMode && backendBaseUrl.isNotBlank()) {
                checkBackendHealth()
            }
        }
    }

    fun checkBackendHealth() {
        if (isDemoMode || integrationRepo == null) {
            _backendReachable.value = true
            _backendStatusMessage.value = "Demo Sandbox Active — enter an HTTPS URL and sign in to test live backend health."
            return
        }
        viewModelScope.launch {
            _backendStatusMessage.value = "Checking HTTPS backend..."
            val res = integrationRepo.checkBackendHealth(localPreferences.value.developerConfig)
            _backendReachable.value = res.reachable
            _backendStatusMessage.value = res.message
        }
    }

    fun startOAuthFlow(context: Context, platform: SocialPlatform) {
        if (isDemoMode) {
            val defaults = DemoDataFixtures.connectedAccounts().first { it.platformEnum() == platform }
            demoAccounts.update { list ->
                list.map { acct ->
                    if (acct.platformEnum() == platform) defaults.copy(lastSyncedEpochMs = System.currentTimeMillis())
                    else acct
                }
            }
            demoTokens.update { list ->
                val defaultTok = DemoDataFixtures.oauthTokens().first { it.platformEnum() == platform }
                list.map { if (it.platformEnum() == platform) defaultTok else it }
            }
            demoPermissions.update { list ->
                val restored = DemoDataFixtures.permissions().associateBy { it.id }
                list.map { perm ->
                    if (perm.platformEnum() == platform) restored[perm.id] ?: perm else perm
                }
            }
            _bannerFeedback.value = BannerFeedback(
                title = "${platform.displayName} Demo Connected",
                message = "Restored simulated ${platform.displayName} sandbox authorization & scopes.",
                isSuccess = true
            )
            return
        }

        viewModelScope.launch {
            val config = localPreferences.value.developerConfig
            val launchResult = if (platform == SocialPlatform.TIKTOK) {
                OAuthManager.buildTikTokAuthorization(config)
            } else {
                OAuthManager.buildInstagramAuthorization(config)
            }
            launchResult.fold(
                onSuccess = { req ->
                    prefsStore.savePendingOAuthSession(req.pendingSession)
                    val launched = OAuthManager.launchBrowserUri(context, req.authorizationUri)
                    if (!launched) {
                        _bannerFeedback.value = BannerFeedback(
                            title = "Browser Unavailable",
                            message = "No browser app found to open ${platform.displayName} OAuth authorization.",
                            isError = true
                        )
                    }
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback(
                        title = "${platform.displayName} Setup Needed",
                        message = err.localizedMessage ?: "Configure credentials in Guided API Setup first.",
                        isError = true
                    )
                }
            )
        }
    }

    fun handleIncomingOAuthUri(uri: Uri) {
        if (isDemoMode || integrationRepo == null) return
        val parsed = OAuthManager.parseCallbackUri(uri) ?: return
        viewModelScope.launch {
            val pending = prefsStore.consumePendingOAuthSession()
            when (parsed) {
                is OAuthCallbackResult.Failure -> {
                    _bannerFeedback.value = BannerFeedback(
                        title = "${parsed.platform?.displayName ?: "OAuth"} Authorization Cancelled",
                        message = parsed.description,
                        isError = true
                    )
                }
                is OAuthCallbackResult.Success -> {
                    val perms = (permissions.value as? UiState.Success)?.data ?: emptyList()
                    val result = integrationRepo.completeOAuthCallback(
                        uid = currentUserId,
                        platform = parsed.platform,
                        code = parsed.code,
                        state = parsed.state,
                        pendingSession = pending,
                        config = localPreferences.value.developerConfig,
                        permissions = perms
                    )
                    result.fold(
                        onSuccess = { msg ->
                            _bannerFeedback.value = BannerFeedback(
                                title = "OAuth Connected",
                                message = msg,
                                isSuccess = true
                            )
                        },
                        onFailure = { err ->
                            _bannerFeedback.value = BannerFeedback(
                                title = "Token Exchange Notice",
                                message = err.localizedMessage ?: "Could not complete OAuth exchange.",
                                isError = true
                            )
                        }
                    )
                }
            }
        }
    }

    fun disconnectPlatform(platform: SocialPlatform) {
        if (isDemoMode) {
            demoAccounts.update { list ->
                list.map { acct ->
                    if (acct.platformEnum() == platform) {
                        acct.copy(
                            connectionStatus = ConnectionStatus.DISCONNECTED.name,
                            handle = "",
                            displayName = "${platform.displayName} Demo (Disconnected)",
                            accountType = AccountType.UNSPECIFIED.name,
                            followerCount = 0L,
                            followingCount = 0L,
                            mediaCount = 0L
                        )
                    } else acct
                }
            }
            demoTokens.update { list ->
                list.map { tok ->
                    if (tok.platformEnum() == platform) {
                        tok.copy(tokenState = TokenState.REVOKED.name, scopeSummary = "Disconnected in Demo Mode")
                    } else tok
                }
            }
            demoPermissions.update { list ->
                list.map { perm ->
                    if (perm.platformEnum() == platform && perm.statusEnum() == PermissionStatus.GRANTED) {
                        perm.copy(status = PermissionStatus.MISSING.name)
                    } else perm
                }
            }
            _bannerFeedback.value = BannerFeedback(
                title = "${platform.displayName} Disconnected (Demo)",
                message = "Simulated disconnect complete. Tap Authorize/Configure anytime to reconnect.",
                isSuccess = true
            )
            return
        }

        viewModelScope.launch {
            val perms = (permissions.value as? UiState.Success)?.data ?: emptyList()
            integrationRepo?.disconnectAccount(
                uid = currentUserId,
                platform = platform,
                config = localPreferences.value.developerConfig,
                permissions = perms
            )?.fold(
                onSuccess = {
                    _bannerFeedback.value = BannerFeedback(
                        title = "${platform.displayName} Disconnected",
                        message = "Token state revoked and platform permissions cleared.",
                        isSuccess = true
                    )
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback(
                        title = "Disconnect Failed",
                        message = err.localizedMessage ?: "Unable to disconnect account.",
                        isError = true
                    )
                }
            )
        }
    }

    fun syncPlatform(platform: SocialPlatform) {
        if (isDemoMode) {
            demoAccounts.update { list ->
                list.map { acct ->
                    if (acct.platformEnum() == platform) {
                        acct.copy(
                            followerCount = acct.followerCount + 12L,
                            lastSyncedEpochMs = System.currentTimeMillis()
                        )
                    } else acct
                }
            }
            _bannerFeedback.value = BannerFeedback(
                title = "${platform.displayName} Demo Sync Complete",
                message = "Refreshed simulated ${platform.displayName} profile & post metrics locally.",
                isSuccess = true
            )
            return
        }

        viewModelScope.launch {
            integrationRepo?.syncPlatformData(
                uid = currentUserId,
                platform = platform,
                config = localPreferences.value.developerConfig
            )?.fold(
                onSuccess = { msg ->
                    _bannerFeedback.value = BannerFeedback("Sync Complete", msg, isSuccess = true)
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback(
                        title = "Sync Unavailable",
                        message = err.localizedMessage ?: "Unable to sync.",
                        isError = true
                    )
                }
            )
        }
    }

    // ---------------- Media Library ----------------

    fun importMediaUri(context: Context, uri: Uri, attachToStudio: Boolean = false) {
        viewModelScope.launch {
            val metadata = withContext(Dispatchers.IO) {
                MediaValidator.extractMetadata(context, uri)
            }
            if (isDemoMode || firestoreRepo == null) {
                val id = "demo_media_${System.currentTimeMillis()}"
                val newItem = MediaFileItem(
                    id = id,
                    userId = currentUserId,
                    localUri = metadata.uriString,
                    displayName = metadata.displayName,
                    mimeType = metadata.mimeType,
                    mediaType = metadata.mediaType.name,
                    sizeBytes = metadata.sizeBytes,
                    durationMs = metadata.durationMs,
                    width = metadata.width,
                    height = metadata.height,
                    tag = "Device Picked",
                    reusedCount = if (attachToStudio) 1L else 0L
                )
                demoMediaFiles.update { listOf(newItem) + it }
                if (attachToStudio) {
                    _studioState.update {
                        it.copy(
                            mediaUri = metadata.uriString,
                            mediaType = metadata.mediaType,
                            mediaMimeType = metadata.mimeType,
                            mediaDurationMs = metadata.durationMs,
                            mediaSizeBytes = metadata.sizeBytes,
                            title = it.title.ifBlank { metadata.displayName.substringBeforeLast('.') }
                        )
                    }
                }
                _bannerFeedback.value = BannerFeedback(
                    title = "Media Added (Demo)",
                    message = "${metadata.displayName} loaded into your local Demo Media Library.",
                    isSuccess = true
                )
                return@launch
            }

            firestoreRepo.saveMediaItem(currentUserId, metadata).fold(
                onSuccess = {
                    if (attachToStudio) {
                        _studioState.update {
                            it.copy(
                                mediaUri = metadata.uriString,
                                mediaType = metadata.mediaType,
                                mediaMimeType = metadata.mimeType,
                                mediaDurationMs = metadata.durationMs,
                                mediaSizeBytes = metadata.sizeBytes,
                                title = it.title.ifBlank { metadata.displayName.substringBeforeLast('.') }
                            )
                        }
                    }
                    _bannerFeedback.value = BannerFeedback(
                        title = "Media Added",
                        message = "${metadata.displayName} saved to your Noir Media Library.",
                        isSuccess = true
                    )
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback(
                        title = "Media Save Failed",
                        message = err.localizedMessage ?: "Could not add media.",
                        isError = true
                    )
                }
            )
        }
    }

    fun reuseMediaInStudio(item: MediaFileItem) {
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null) {
                demoMediaFiles.update { list ->
                    list.map { if (it.id == item.id) it.copy(reusedCount = it.reusedCount + 1L) else it }
                }
            } else {
                firestoreRepo.incrementMediaReuse(currentUserId, item.id)
            }
            _studioState.update {
                it.copy(
                    mediaUri = item.localUri,
                    mediaType = item.mediaKind(),
                    mediaMimeType = item.mimeType,
                    mediaDurationMs = item.durationMs,
                    mediaSizeBytes = item.sizeBytes,
                    title = it.title.ifBlank { item.displayName.substringBeforeLast('.') }
                )
            }
            _bannerFeedback.value = BannerFeedback(
                title = "Loaded in Studio",
                message = "Reusing ${item.displayName} without duplicating files.",
                isSuccess = true
            )
        }
    }

    fun deleteMediaItem(mediaId: String) {
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null) {
                demoMediaFiles.update { list -> list.filterNot { it.id == mediaId } }
            } else {
                firestoreRepo.deleteMediaItem(currentUserId, mediaId)
            }
        }
    }

    // ---------------- Publishing Studio ----------------

    fun updateStudioState(transform: (StudioDraftEditorState) -> StudioDraftEditorState) {
        _studioState.update(transform)
    }

    fun resetStudioDraft() {
        _studioState.value = StudioDraftEditorState()
        _bannerFeedback.value = BannerFeedback(
            title = "Fresh Draft Ready",
            message = "Studio fields cleared for a new post."
        )
    }

    fun toggleStudioPlatform(platform: SocialPlatform) {
        _studioState.update { current ->
            val next = current.targetPlatforms.toMutableSet()
            if (platform in next) {
                if (next.size > 1) next.remove(platform)
            } else {
                next.add(platform)
            }
            current.copy(targetPlatforms = next)
        }
    }

    fun loadDraftIntoStudio(draft: PostDraft) {
        _studioState.value = StudioDraftEditorState(
            editingDraftId = draft.id,
            title = draft.title,
            captionTikTok = draft.captionTikTok,
            captionInstagram = draft.captionInstagram,
            hashtags = draft.hashtags,
            targetPlatforms = draft.targetPlatforms.mapNotNull { raw ->
                enumValues<SocialPlatform>().firstOrNull { it.name == raw }
            }.toSet().ifEmpty { setOf(SocialPlatform.TIKTOK) },
            mediaUri = draft.mediaUri,
            mediaType = draft.mediaKind(),
            mediaMimeType = draft.mediaMimeType,
            mediaDurationMs = draft.mediaDurationMs ?: 0L,
            mediaSizeBytes = draft.mediaSizeBytes ?: 0L,
            tiktokPrivacy = draft.privacyEnum(),
            allowComments = draft.allowComments,
            allowDuet = draft.allowDuet,
            allowStitch = draft.allowStitch,
            shareToFeed = draft.shareToFeed,
            publishAsReel = draft.publishAsReel
        )
    }

    fun validateStudioMedia(): MediaValidationResult {
        val s = _studioState.value
        return MediaValidator.validateForPlatforms(
            platforms = s.targetPlatforms,
            captionTikTok = s.captionTikTok,
            captionInstagram = s.captionInstagram,
            hashtags = s.hashtags,
            mediaType = s.mediaType,
            mimeType = s.mediaMimeType,
            sizeBytes = s.mediaSizeBytes,
            durationMs = s.mediaDurationMs
        )
    }

    fun saveStudioDraft() {
        val s = _studioState.value
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null) {
                val id = s.editingDraftId ?: "demo_draft_${System.currentTimeMillis()}"
                val draftObj = PostDraft(
                    id = id,
                    userId = currentUserId,
                    title = s.title.ifBlank { "Untitled Studio Draft" },
                    captionTikTok = s.captionTikTok,
                    captionInstagram = s.captionInstagram,
                    hashtags = s.hashtags,
                    targetPlatforms = s.targetPlatforms.map { it.name },
                    mediaUri = s.mediaUri,
                    mediaType = s.mediaType.name,
                    mediaMimeType = s.mediaMimeType,
                    mediaDurationMs = s.mediaDurationMs,
                    mediaSizeBytes = s.mediaSizeBytes,
                    tiktokPrivacy = s.tiktokPrivacy.name,
                    allowComments = s.allowComments,
                    allowDuet = s.allowDuet,
                    allowStitch = s.allowStitch,
                    shareToFeed = s.shareToFeed,
                    publishAsReel = s.publishAsReel,
                    status = DraftStatus.DRAFT.name
                )
                demoDrafts.update { list -> listOf(draftObj) + list.filterNot { it.id == id } }
                _studioState.update { it.copy(editingDraftId = id) }
                _bannerFeedback.value = BannerFeedback(
                    title = "Draft Saved (Demo)",
                    message = "Saved locally in Demo Sandbox.",
                    isSuccess = true
                )
                return@launch
            }

            _studioState.update { it.copy(isBusy = true) }
            val result = firestoreRepo.saveDraft(
                uid = currentUserId,
                existingDraftId = s.editingDraftId,
                title = s.title,
                captionTikTok = s.captionTikTok,
                captionInstagram = s.captionInstagram,
                hashtags = s.hashtags,
                targetPlatforms = s.targetPlatforms.map { it.name },
                mediaUri = s.mediaUri,
                mediaType = s.mediaType,
                mediaMimeType = s.mediaMimeType,
                mediaDurationMs = s.mediaDurationMs,
                mediaSizeBytes = s.mediaSizeBytes,
                tiktokPrivacy = s.tiktokPrivacy,
                allowComments = s.allowComments,
                allowDuet = s.allowDuet,
                allowStitch = s.allowStitch,
                shareToFeed = s.shareToFeed,
                publishAsReel = s.publishAsReel,
                status = DraftStatus.DRAFT
            )
            _studioState.update { cur ->
                cur.copy(
                    isBusy = false,
                    editingDraftId = result.getOrNull() ?: cur.editingDraftId
                )
            }
            result.fold(
                onSuccess = {
                    _bannerFeedback.value = BannerFeedback("Draft Saved", "Your cross-platform draft is synced to Firestore.", isSuccess = true)
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback("Draft Save Failed", err.localizedMessage ?: "Error saving draft.", isError = true)
                }
            )
        }
    }

    fun publishFromStudio() {
        val validation = validateStudioMedia()
        if (!validation.valid) {
            _bannerFeedback.value = BannerFeedback(
                title = "Media Validation Failed",
                message = validation.errors.joinToString("\n"),
                isError = true
            )
            return
        }

        val s = _studioState.value
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null || integrationRepo == null) {
                val now = System.currentTimeMillis()
                val draftId = s.editingDraftId ?: "demo_draft_$now"
                val draftObj = PostDraft(
                    id = draftId,
                    userId = currentUserId,
                    title = s.title.ifBlank { "Studio Post" },
                    captionTikTok = s.captionTikTok,
                    captionInstagram = s.captionInstagram,
                    hashtags = s.hashtags,
                    targetPlatforms = s.targetPlatforms.map { it.name },
                    mediaUri = s.mediaUri,
                    mediaType = s.mediaType.name,
                    mediaMimeType = s.mediaMimeType,
                    mediaDurationMs = s.mediaDurationMs,
                    mediaSizeBytes = s.mediaSizeBytes,
                    tiktokPrivacy = s.tiktokPrivacy.name,
                    allowComments = s.allowComments,
                    allowDuet = s.allowDuet,
                    allowStitch = s.allowStitch,
                    shareToFeed = s.shareToFeed,
                    publishAsReel = s.publishAsReel,
                    status = DraftStatus.PUBLISHED.name
                )
                demoDrafts.update { list -> listOf(draftObj) + list.filterNot { it.id == draftId } }

                val newResults = mutableListOf<PublishingResult>()
                val newPosts = mutableListOf<SocialPost>()
                for (platform in s.targetPlatforms) {
                    val hasScope = demoPermissions.value.any {
                        it.platformEnum() == platform &&
                            it.statusEnum() == PermissionStatus.GRANTED &&
                            (it.scopeName == "video.publish" || it.scopeName == "video.upload" || it.scopeName == "instagram_business_content_publish")
                    }
                    if (hasScope) {
                        val extId = "demo_${platform.name.lowercase()}_$now"
                        newResults.add(
                            PublishingResult(
                                id = "demo_res_${platform.name}_$now",
                                userId = currentUserId,
                                jobId = "demo_job_$now",
                                draftId = draftId,
                                platform = platform.name,
                                status = ResultStatus.PUBLISHED.name,
                                progressPercent = 100L,
                                externalPostId = extId,
                                permalink = if (platform == SocialPlatform.TIKTOK) "https://www.tiktok.com/" else "https://www.instagram.com/"
                            )
                        )
                        val cap = if (platform == SocialPlatform.TIKTOK) s.captionTikTok else s.captionInstagram
                        newPosts.add(
                            SocialPost(
                                id = extId,
                                userId = currentUserId,
                                platform = platform.name,
                                externalPostId = extId,
                                permalink = if (platform == SocialPlatform.TIKTOK) "https://www.tiktok.com/" else "https://www.instagram.com/",
                                caption = "$cap ${s.hashtags}".trim().ifBlank { draftObj.title },
                                mediaType = s.mediaType.name,
                                thumbnailUrl = s.mediaUri,
                                publishedAtIso = "Just now",
                                metricsAvailable = true,
                                syncSource = "demo_sandbox"
                            )
                        )
                    } else {
                        newResults.add(
                            PublishingResult(
                                id = "demo_res_${platform.name}_$now",
                                userId = currentUserId,
                                jobId = "demo_job_$now",
                                draftId = draftId,
                                platform = platform.name,
                                status = ResultStatus.BLOCKED_MISSING_SCOPE.name,
                                progressPercent = 0L,
                                errorCode = "DEMO_DISCONNECTED",
                                errorMessage = "${platform.displayName} is disconnected in Demo Mode. Reconnect in Account Hub and tap Retry."
                            )
                        )
                    }
                }
                demoResults.update { newResults + it }
                if (newPosts.isNotEmpty()) {
                    demoPosts.update { newPosts + it }
                }
                _studioState.update { it.copy(editingDraftId = draftId) }
                _bannerFeedback.value = BannerFeedback(
                    title = "Simulated Publish Complete",
                    message = "Processed ${s.targetPlatforms.size} target platform(s) in Demo Sandbox.",
                    isSuccess = newResults.all { it.statusEnum() == ResultStatus.PUBLISHED }
                )
                return@launch
            }

            _studioState.update { it.copy(isBusy = true) }
            val draftIdRes = firestoreRepo.saveDraft(
                uid = currentUserId,
                existingDraftId = s.editingDraftId,
                title = s.title,
                captionTikTok = s.captionTikTok,
                captionInstagram = s.captionInstagram,
                hashtags = s.hashtags,
                targetPlatforms = s.targetPlatforms.map { it.name },
                mediaUri = s.mediaUri,
                mediaType = s.mediaType,
                mediaMimeType = s.mediaMimeType,
                mediaDurationMs = s.mediaDurationMs,
                mediaSizeBytes = s.mediaSizeBytes,
                tiktokPrivacy = s.tiktokPrivacy,
                allowComments = s.allowComments,
                allowDuet = s.allowDuet,
                allowStitch = s.allowStitch,
                shareToFeed = s.shareToFeed,
                publishAsReel = s.publishAsReel,
                status = DraftStatus.PUBLISHING
            )
            val draftId = draftIdRes.getOrElse { err ->
                _studioState.update { it.copy(isBusy = false) }
                _bannerFeedback.value = BannerFeedback("Publish Error", err.localizedMessage ?: "Failed to create draft.", isError = true)
                return@launch
            }
            val draftObj = PostDraft(
                id = draftId,
                userId = currentUserId,
                title = s.title.ifBlank { "Studio Post" },
                captionTikTok = s.captionTikTok,
                captionInstagram = s.captionInstagram,
                hashtags = s.hashtags,
                targetPlatforms = s.targetPlatforms.map { it.name },
                mediaUri = s.mediaUri,
                mediaType = s.mediaType.name,
                mediaMimeType = s.mediaMimeType,
                mediaDurationMs = s.mediaDurationMs,
                mediaSizeBytes = s.mediaSizeBytes,
                tiktokPrivacy = s.tiktokPrivacy.name,
                allowComments = s.allowComments,
                allowDuet = s.allowDuet,
                allowStitch = s.allowStitch,
                shareToFeed = s.shareToFeed,
                publishAsReel = s.publishAsReel,
                status = DraftStatus.PUBLISHING.name
            )
            val perms = (permissions.value as? UiState.Success)?.data ?: emptyList()
            val pubRes = integrationRepo.executeCrossPlatformPublish(
                uid = currentUserId,
                draft = draftObj,
                platforms = s.targetPlatforms.toList(),
                config = localPreferences.value.developerConfig,
                permissions = perms
            )
            _studioState.update { it.copy(isBusy = false, editingDraftId = draftId) }
            pubRes.fold(
                onSuccess = { msg ->
                    _bannerFeedback.value = BannerFeedback("Publishing Run Complete", msg, isSuccess = false)
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback("Publishing Error", err.localizedMessage ?: "Publishing failed.", isError = true)
                }
            )
        }
    }

    fun retryPublishingResult(result: PublishingResult) {
        if (isDemoMode || integrationRepo == null) {
            demoResults.update { list ->
                list.map { item ->
                    if (item.id == result.id) {
                        item.copy(
                            status = ResultStatus.PUBLISHED.name,
                            progressPercent = 100L,
                            errorCode = null,
                            errorMessage = null,
                            retryCount = item.retryCount + 1L
                        )
                    } else item
                }
            }
            _bannerFeedback.value = BannerFeedback(
                title = "Demo Retry Succeeded",
                message = "${result.platformEnum().displayName} marked Published in Demo Sandbox.",
                isSuccess = true
            )
            return
        }

        val draftList = (drafts.value as? UiState.Success)?.data ?: emptyList()
        val draft = draftList.firstOrNull { it.id == result.draftId } ?: return
        viewModelScope.launch {
            val perms = (permissions.value as? UiState.Success)?.data ?: emptyList()
            integrationRepo.retryFailedResult(
                uid = currentUserId,
                result = result,
                draft = draft,
                config = localPreferences.value.developerConfig,
                permissions = perms
            ).fold(
                onSuccess = { msg ->
                    _bannerFeedback.value = BannerFeedback("Retry Complete", msg)
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback("Retry Failed", err.localizedMessage ?: "Retry failed.", isError = true)
                }
            )
        }
    }

    fun scheduleStudioDraft(hoursFromNow: Long) {
        val s = _studioState.value
        val scheduledMs = System.currentTimeMillis() + (hoursFromNow * 3600_000L)
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null) {
                val now = System.currentTimeMillis()
                val draftId = s.editingDraftId ?: "demo_draft_$now"
                val newItems = s.targetPlatforms.map { platform ->
                    val caption = if (platform == SocialPlatform.TIKTOK) s.captionTikTok else s.captionInstagram
                    ScheduledPost(
                        id = "demo_sched_${platform.name}_$now",
                        userId = currentUserId,
                        draftId = draftId,
                        platform = platform.name,
                        caption = "$caption ${s.hashtags}".trim().ifBlank { s.title.ifBlank { "Scheduled Studio Post" } },
                        mediaUri = s.mediaUri,
                        mediaType = s.mediaType.name,
                        scheduledForEpochMs = scheduledMs,
                        executionMode = ExecutionMode.BACKEND_TRIGGER.name,
                        status = ScheduledStatus.SCHEDULED.name,
                        statusNote = "Scheduled in Demo Content Calendar (+${hoursFromNow}h)."
                    )
                }
                demoScheduledPosts.update { newItems + it }
                _bannerFeedback.value = BannerFeedback(
                    title = "Added to Demo Calendar",
                    message = "Scheduled for +${hoursFromNow}h across ${s.targetPlatforms.size} platform(s).",
                    isSuccess = true
                )
                return@launch
            }

            val hasBackend = localPreferences.value.developerConfig.hasValidBackendUrl
            val draftId = firestoreRepo.saveDraft(
                uid = currentUserId,
                existingDraftId = s.editingDraftId,
                title = s.title,
                captionTikTok = s.captionTikTok,
                captionInstagram = s.captionInstagram,
                hashtags = s.hashtags,
                targetPlatforms = s.targetPlatforms.map { it.name },
                mediaUri = s.mediaUri,
                mediaType = s.mediaType,
                mediaMimeType = s.mediaMimeType,
                mediaDurationMs = s.mediaDurationMs,
                mediaSizeBytes = s.mediaSizeBytes,
                tiktokPrivacy = s.tiktokPrivacy,
                allowComments = s.allowComments,
                allowDuet = s.allowDuet,
                allowStitch = s.allowStitch,
                shareToFeed = s.shareToFeed,
                publishAsReel = s.publishAsReel,
                status = DraftStatus.SCHEDULED,
                scheduledForEpochMs = scheduledMs
            ).getOrElse { err ->
                _bannerFeedback.value = BannerFeedback("Schedule Error", err.localizedMessage ?: "Could not save draft.", isError = true)
                return@launch
            }

            for (platform in s.targetPlatforms) {
                val caption = if (platform == SocialPlatform.TIKTOK) s.captionTikTok else s.captionInstagram
                val mode = if (hasBackend) ExecutionMode.BACKEND_TRIGGER else ExecutionMode.REMINDER_ONLY
                val statusNote = if (hasBackend) {
                    "Queued for official backend trigger once publishing scope is granted."
                } else {
                    "Reminder only: configure HTTPS backend to execute scheduled publishing."
                }
                firestoreRepo.schedulePost(
                    uid = currentUserId,
                    draftId = draftId,
                    platform = platform,
                    caption = "$caption ${s.hashtags}".trim(),
                    mediaUri = s.mediaUri,
                    mediaType = s.mediaType,
                    scheduledForEpochMs = scheduledMs,
                    executionMode = mode,
                    status = ScheduledStatus.SCHEDULED,
                    statusNote = statusNote
                )
            }
            _bannerFeedback.value = BannerFeedback(
                title = "Added to Content Calendar",
                message = "Scheduled for +${hoursFromNow}h (${if (hasBackend) "Backend Trigger" else "Reminder Only"}).",
                isSuccess = true
            )
        }
    }

    fun cancelScheduledPost(scheduledId: String) {
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null) {
                demoScheduledPosts.update { list ->
                    list.map { if (it.id == scheduledId) it.copy(status = ScheduledStatus.CANCELLED.name) else it }
                }
            } else {
                firestoreRepo.cancelScheduledPost(currentUserId, scheduledId)
            }
        }
    }

    fun deleteDraft(draftId: String) {
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null) {
                demoDrafts.update { list -> list.filterNot { it.id == draftId } }
            } else {
                firestoreRepo.deleteDraft(currentUserId, draftId)
            }
        }
    }

    fun replyToComment(comment: SocialComment, replyText: String) {
        if (replyText.isBlank()) return
        if (isDemoMode || integrationRepo == null) {
            demoComments.update { list ->
                list.map {
                    if (it.id == comment.id) it.copy(replied = true, replyText = replyText.trim()) else it
                }
            }
            _bannerFeedback.value = BannerFeedback(
                title = "Demo Reply Posted",
                message = "Simulated reply to @${comment.authorHandle} recorded locally.",
                isSuccess = true
            )
            return
        }
        viewModelScope.launch {
            val perms = (permissions.value as? UiState.Success)?.data ?: emptyList()
            integrationRepo.replyToInstagramComment(
                uid = currentUserId,
                commentId = comment.id,
                externalCommentId = comment.externalCommentId,
                replyText = replyText,
                config = localPreferences.value.developerConfig,
                permissions = perms
            ).fold(
                onSuccess = {
                    _bannerFeedback.value = BannerFeedback("Reply Posted", "Comment reply sent via official API.", isSuccess = true)
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback("Reply Blocked", err.localizedMessage ?: "Failed to reply.", isError = true)
                }
            )
        }
    }

    fun sendInstagramDmReply(threadId: String, message: String) {
        if (message.isBlank()) return
        if (isDemoMode || integrationRepo == null) {
            demoConversations.update { list ->
                list.map { conv ->
                    if (conv.externalThreadId == threadId || conv.id == threadId) {
                        conv.copy(
                            lastMessagePreview = "You: ${message.trim()}",
                            unreadCount = 0L,
                            lastMessageAtIso = "Just now"
                        )
                    } else conv
                }
            }
            _bannerFeedback.value = BannerFeedback(
                title = "Demo Message Sent",
                message = "Simulated Instagram Professional DM reply added to thread.",
                isSuccess = true
            )
            return
        }
        viewModelScope.launch {
            val perms = (permissions.value as? UiState.Success)?.data ?: emptyList()
            integrationRepo.sendInstagramDirectReply(
                threadId = threadId,
                messageText = message,
                config = localPreferences.value.developerConfig,
                permissions = perms
            ).fold(
                onSuccess = {
                    _bannerFeedback.value = BannerFeedback("Message Sent", "Sent via Instagram Professional Messaging.", isSuccess = true)
                },
                onFailure = { err ->
                    _bannerFeedback.value = BannerFeedback("Messaging Unavailable", err.localizedMessage ?: "Failed to send message.", isError = true)
                }
            )
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            if (isDemoMode || firestoreRepo == null) {
                demoNotifications.update { list ->
                    list.map { if (it.id == notificationId) it.copy(read = true) else it }
                }
            } else {
                firestoreRepo.markNotificationRead(currentUserId, notificationId)
            }
        }
    }

    companion object {
        private const val TAG = "NoirMainVM"
    }
}
