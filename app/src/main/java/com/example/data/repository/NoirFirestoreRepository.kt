package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.oauth.ApiReadinessEngine
import com.example.domain.model.AccountType
import com.example.domain.model.AnalyticsSnapshot
import com.example.domain.model.AppNotification
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.DraftStatus
import com.example.domain.model.ExecutionMode
import com.example.domain.model.InboxConversation
import com.example.domain.model.JobStatus
import com.example.domain.model.MediaFileItem
import com.example.domain.model.MediaKind
import com.example.domain.model.NotificationCategory
import com.example.domain.model.OAuthTokenRecord
import com.example.domain.model.PermissionStatus
import com.example.domain.model.PlatformPermission
import com.example.domain.model.PostDraft
import com.example.domain.model.PublishingJob
import com.example.domain.model.PublishingResult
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
import com.example.domain.model.buildCreateMap
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NoirFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T : Any> observeSubcollection(
        uid: String,
        collectionName: String,
        noinline queryTransform: (Query) -> Query = { it }
    ): Flow<List<T>> = flow {
        val activeUid = auth.currentUser?.uid
        if (activeUid.isNullOrBlank() || activeUid != uid) {
            throw IllegalStateException("Unauthenticated session for $collectionName")
        }
        val path = "users/$uid/$collectionName"
        val baseRef = userDoc(uid).collection(collectionName)
        emitAll(
            queryTransform(baseRef)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val activeUid = auth.currentUser?.uid
        if (activeUid.isNullOrBlank() || activeUid != uid) {
            throw IllegalStateException("Unauthenticated session for user profile")
        }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeConnectedAccounts(uid: String): Flow<List<ConnectedAccount>> =
        observeSubcollection(uid, "connected_accounts")

    fun observeOAuthTokens(uid: String): Flow<List<OAuthTokenRecord>> =
        observeSubcollection(uid, "oauth_tokens")

    fun observePermissions(uid: String): Flow<List<PlatformPermission>> =
        observeSubcollection(uid, "permissions")

    fun observePosts(uid: String): Flow<List<SocialPost>> =
        observeSubcollection(uid, "posts")

    fun observeDrafts(uid: String): Flow<List<PostDraft>> =
        observeSubcollection(uid, "drafts")

    fun observePublishingJobs(uid: String): Flow<List<PublishingJob>> =
        observeSubcollection(uid, "publishing_jobs")

    fun observePublishingResults(uid: String): Flow<List<PublishingResult>> =
        observeSubcollection(uid, "publishing_results")

    fun observeComments(uid: String): Flow<List<SocialComment>> =
        observeSubcollection(uid, "comments")

    fun observeConversations(uid: String): Flow<List<InboxConversation>> =
        observeSubcollection(uid, "conversations")

    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        observeSubcollection(uid, "notifications")

    fun observeAnalyticsSnapshots(uid: String): Flow<List<AnalyticsSnapshot>> =
        observeSubcollection(uid, "analytics_snapshots")

    fun observeMediaFiles(uid: String): Flow<List<MediaFileItem>> =
        observeSubcollection(uid, "media_files")

    fun observeScheduledPosts(uid: String): Flow<List<ScheduledPost>> =
        observeSubcollection(uid, "scheduled_posts")

    suspend fun bootstrapUserWorkspaceIfNeeded(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "User ID mismatch" }
            val profileSnap = userDoc(uid).get().await()
            if (!profileSnap.exists()) {
                val displayName = user.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Noir Creator"
                val email = user.email.orEmpty().take(160)
                val photoUrl = user.photoUrl?.toString()?.take(500)
                val payload = buildCreateMap(
                    listOf(
                        "userId" to uid,
                        "displayName" to displayName,
                        "email" to email,
                        "photoUrl" to photoUrl,
                        "preferredTheme" to ThemePreference.DARK.name,
                        "notificationsEnabled" to true,
                        "hapticsEnabled" to true,
                        "analyticsWindowDays" to 30L
                    )
                )
                userDoc(uid).set(payload).await()
            }

            // Ensure initial platform connection slots exist (never fake connected data!)
            val accountsRef = userDoc(uid).collection("connected_accounts")
            val ttDoc = accountsRef.document("tiktok_primary").get().await()
            if (!ttDoc.exists()) {
                accountsRef.document("tiktok_primary").set(
                    buildCreateMap(
                        listOf(
                            "userId" to uid,
                            "platform" to SocialPlatform.TIKTOK.name,
                            "connectionStatus" to ConnectionStatus.CONFIG_REQUIRED.name,
                            "handle" to "",
                            "displayName" to "TikTok Official Account",
                            "accountType" to AccountType.UNSPECIFIED.name,
                            "followerCount" to 0L,
                            "followingCount" to 0L,
                            "mediaCount" to 0L
                        )
                    )
                ).await()
            }

            val igDoc = accountsRef.document("instagram_primary").get().await()
            if (!igDoc.exists()) {
                accountsRef.document("instagram_primary").set(
                    buildCreateMap(
                        listOf(
                            "userId" to uid,
                            "platform" to SocialPlatform.INSTAGRAM.name,
                            "connectionStatus" to ConnectionStatus.CONFIG_REQUIRED.name,
                            "handle" to "",
                            "displayName" to "Instagram Professional Account",
                            "accountType" to AccountType.UNSPECIFIED.name,
                            "followerCount" to 0L,
                            "followingCount" to 0L,
                            "mediaCount" to 0L
                        )
                    )
                ).await()
            }

            // Ensure token lifecycle metadata slots exist
            val tokensRef = userDoc(uid).collection("oauth_tokens")
            if (!tokensRef.document("tok_tiktok_primary").get().await().exists()) {
                tokensRef.document("tok_tiktok_primary").set(
                    buildCreateMap(
                        listOf(
                            "userId" to uid,
                            "accountId" to "tiktok_primary",
                            "platform" to SocialPlatform.TIKTOK.name,
                            "tokenState" to TokenState.NOT_AUTHORIZED.name,
                            "backendManaged" to true,
                            "refreshSupported" to true,
                            "expiresAtEpochMs" to 0L,
                            "scopeSummary" to "None granted yet"
                        )
                    )
                ).await()
            }
            if (!tokensRef.document("tok_instagram_primary").get().await().exists()) {
                tokensRef.document("tok_instagram_primary").set(
                    buildCreateMap(
                        listOf(
                            "userId" to uid,
                            "accountId" to "instagram_primary",
                            "platform" to SocialPlatform.INSTAGRAM.name,
                            "tokenState" to TokenState.NOT_AUTHORIZED.name,
                            "backendManaged" to true,
                            "refreshSupported" to true,
                            "expiresAtEpochMs" to 0L,
                            "scopeSummary" to "None granted yet"
                        )
                    )
                ).await()
            }

            // Ensure official permissions checklist exists
            val permsRef = userDoc(uid).collection("permissions")
            val existingPerms = permsRef.get().await()
            if (existingPerms.isEmpty) {
                val defaults = ApiReadinessEngine.defaultPermissions(uid)
                val batch = db.batch()
                defaults.forEach { perm ->
                    batch.set(
                        permsRef.document(perm.id),
                        buildCreateMap(
                            listOf(
                                "userId" to uid,
                                "platform" to perm.platform,
                                "scopeName" to perm.scopeName,
                                "capabilityName" to perm.capabilityName,
                                "status" to perm.status,
                                "requiresAppReview" to perm.requiresAppReview,
                                "requiresBusinessVerification" to perm.requiresBusinessVerification,
                                "rationale" to perm.rationale
                            )
                        )
                    )
                }
                batch.commit().await()
            }

            // Initial onboarding system notification if none exist
            val notifRef = userDoc(uid).collection("notifications")
            if (notifRef.limit(1).get().await().isEmpty) {
                notifRef.document("notif_setup_welcome").set(
                    buildCreateMap(
                        listOf(
                            "userId" to uid,
                            "platform" to "SYSTEM",
                            "category" to NotificationCategory.PERMISSION.name,
                            "title" to "Complete Official API Setup",
                            "body" to "Open Guided API Setup to configure your TikTok Client Key, Instagram App ID, and HTTPS OAuth backend.",
                            "read" to false,
                            "actionRoute" to "api_setup"
                        )
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(
        uid: String,
        preferredTheme: ThemePreference,
        notificationsEnabled: Boolean,
        hapticsEnabled: Boolean,
        analyticsWindowDays: Long
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).update(
                mapOf(
                    "preferredTheme" to preferredTheme.name,
                    "notificationsEnabled" to notificationsEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "analyticsWindowDays" to analyticsWindowDays.coerceIn(7L, 90L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAccountConnection(
        uid: String,
        accountId: String,
        status: ConnectionStatus,
        handle: String,
        displayName: String,
        accountType: AccountType,
        externalAccountId: String?,
        avatarUrl: String?,
        bio: String?,
        followerCount: Long,
        followingCount: Long,
        mediaCount: Long,
        lastError: String?,
        tokenExpiresEpochMs: Long?
    ): Result<Unit> {
        val path = "users/$uid/connected_accounts/$accountId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            val updates = LinkedHashMap<String, Any>()
            updates["connectionStatus"] = status.name
            updates["handle"] = handle.take(64)
            updates["displayName"] = displayName.take(80)
            updates["accountType"] = accountType.name
            updates["followerCount"] = followerCount.coerceAtLeast(0L)
            updates["followingCount"] = followingCount.coerceAtLeast(0L)
            updates["mediaCount"] = mediaCount.coerceAtLeast(0L)
            updates["lastSyncedEpochMs"] = System.currentTimeMillis()
            if (externalAccountId != null) updates["externalAccountId"] = externalAccountId.take(128)
            if (avatarUrl != null) updates["avatarUrl"] = avatarUrl.take(500)
            if (bio != null) updates["bio"] = bio.take(500)
            if (lastError != null) updates["lastError"] = lastError.take(400)
            if (tokenExpiresEpochMs != null) updates["tokenExpiresEpochMs"] = tokenExpiresEpochMs.coerceAtLeast(0L)
            updates["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("connected_accounts").document(accountId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOAuthTokenRecord(
        uid: String,
        tokenId: String,
        state: TokenState,
        expiresAtEpochMs: Long,
        scopeSummary: String
    ): Result<Unit> {
        val path = "users/$uid/oauth_tokens/$tokenId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("oauth_tokens").document(tokenId).update(
                mapOf(
                    "tokenState" to state.name,
                    "expiresAtEpochMs" to expiresAtEpochMs.coerceAtLeast(0L),
                    "scopeSummary" to scopeSummary.take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePermissionStatus(
        uid: String,
        permissionId: String,
        status: PermissionStatus
    ): Result<Unit> {
        val path = "users/$uid/permissions/$permissionId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("permissions").document(permissionId).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMediaItem(uid: String, metadata: ExtractedMediaMetadata, tag: String? = null): Result<String> {
        val ref = userDoc(uid).collection("media_files").document()
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            val payload = buildCreateMap(
                listOf(
                    "userId" to uid,
                    "localUri" to metadata.uriString.take(600),
                    "displayName" to metadata.displayName.ifBlank { "media_item" }.take(150),
                    "mimeType" to metadata.mimeType.ifBlank { "application/octet-stream" }.take(100),
                    "mediaType" to if (metadata.mediaType == MediaKind.VIDEO) "VIDEO" else "IMAGE",
                    "sizeBytes" to metadata.sizeBytes.coerceAtLeast(0L),
                    "durationMs" to metadata.durationMs.coerceAtLeast(0L),
                    "width" to metadata.width.coerceAtLeast(0L),
                    "height" to metadata.height.coerceAtLeast(0L),
                    "tag" to tag?.takeIf { it.isNotBlank() }?.take(64),
                    "reusedCount" to 0L
                )
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun incrementMediaReuse(uid: String, mediaId: String): Result<Unit> {
        val path = "users/$uid/media_files/$mediaId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("media_files").document(mediaId).update(
                mapOf(
                    "reusedCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMediaItem(uid: String, mediaId: String): Result<Unit> {
        val path = "users/$uid/media_files/$mediaId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("media_files").document(mediaId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDraft(
        uid: String,
        existingDraftId: String?,
        title: String,
        captionTikTok: String,
        captionInstagram: String,
        hashtags: String,
        targetPlatforms: List<String>,
        mediaUri: String?,
        mediaType: MediaKind,
        mediaMimeType: String?,
        mediaDurationMs: Long?,
        mediaSizeBytes: Long?,
        tiktokPrivacy: TikTokPrivacy,
        allowComments: Boolean,
        allowDuet: Boolean,
        allowStitch: Boolean,
        shareToFeed: Boolean,
        publishAsReel: Boolean,
        status: DraftStatus = DraftStatus.DRAFT,
        scheduledForEpochMs: Long? = null
    ): Result<String> {
        val cleanTitle = title.trim().ifBlank { "Untitled Studio Draft" }.take(120)
        val cleanPlatforms = targetPlatforms.filter { it == "TIKTOK" || it == "INSTAGRAM" }
            .ifEmpty { listOf("TIKTOK") }
            .distinct()
        val safeMediaType = when (mediaType) {
            MediaKind.IMAGE, MediaKind.VIDEO, MediaKind.CAROUSEL, MediaKind.NONE -> mediaType.name
            MediaKind.REEL -> MediaKind.VIDEO.name
        }
        val docRef = if (!existingDraftId.isNullOrBlank()) {
            userDoc(uid).collection("drafts").document(existingDraftId)
        } else {
            userDoc(uid).collection("drafts").document()
        }

        return try {
            check(requireUserId() == uid) { "User mismatch" }
            if (existingDraftId.isNullOrBlank()) {
                val payload = buildCreateMap(
                    listOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "captionTikTok" to captionTikTok.take(2200),
                        "captionInstagram" to captionInstagram.take(2200),
                        "hashtags" to hashtags.take(500),
                        "targetPlatforms" to cleanPlatforms,
                        "mediaUri" to mediaUri?.take(600),
                        "mediaType" to safeMediaType,
                        "mediaMimeType" to mediaMimeType?.take(100),
                        "mediaDurationMs" to mediaDurationMs?.coerceAtLeast(0L),
                        "mediaSizeBytes" to mediaSizeBytes?.coerceAtLeast(0L),
                        "tiktokPrivacy" to tiktokPrivacy.name,
                        "allowComments" to allowComments,
                        "allowDuet" to allowDuet,
                        "allowStitch" to allowStitch,
                        "shareToFeed" to shareToFeed,
                        "publishAsReel" to publishAsReel,
                        "status" to status.name,
                        "scheduledForEpochMs" to scheduledForEpochMs?.coerceAtLeast(0L)
                    )
                )
                docRef.set(payload).await()
            } else {
                val updates = LinkedHashMap<String, Any>()
                updates["title"] = cleanTitle
                updates["captionTikTok"] = captionTikTok.take(2200)
                updates["captionInstagram"] = captionInstagram.take(2200)
                updates["hashtags"] = hashtags.take(500)
                updates["targetPlatforms"] = cleanPlatforms
                updates["mediaType"] = safeMediaType
                updates["tiktokPrivacy"] = tiktokPrivacy.name
                updates["allowComments"] = allowComments
                updates["allowDuet"] = allowDuet
                updates["allowStitch"] = allowStitch
                updates["shareToFeed"] = shareToFeed
                updates["publishAsReel"] = publishAsReel
                updates["status"] = status.name
                if (mediaUri != null) updates["mediaUri"] = mediaUri.take(600)
                if (mediaMimeType != null) updates["mediaMimeType"] = mediaMimeType.take(100)
                if (mediaDurationMs != null) updates["mediaDurationMs"] = mediaDurationMs.coerceAtLeast(0L)
                if (mediaSizeBytes != null) updates["mediaSizeBytes"] = mediaSizeBytes.coerceAtLeast(0L)
                if (scheduledForEpochMs != null) updates["scheduledForEpochMs"] = scheduledForEpochMs.coerceAtLeast(0L)
                updates["updatedAt"] = FieldValue.serverTimestamp()
                docRef.update(updates).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteDraft(uid: String, draftId: String): Result<Unit> {
        val path = "users/$uid/drafts/$draftId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("drafts").document(draftId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createPublishingJobAndResults(
        uid: String,
        draftId: String,
        idempotencyKey: String,
        platforms: List<SocialPlatform>
    ): Result<Pair<String, Map<SocialPlatform, String>>> {
        val jobRef = userDoc(uid).collection("publishing_jobs").document()
        val resultsRef = userDoc(uid).collection("publishing_results")
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            val batch = db.batch()
            batch.set(
                jobRef,
                buildCreateMap(
                    listOf(
                        "userId" to uid,
                        "draftId" to draftId,
                        "idempotencyKey" to idempotencyKey.take(128),
                        "targetPlatforms" to platforms.map { it.name },
                        "overallStatus" to JobStatus.IN_PROGRESS.name
                    )
                )
            )
            val resultIds = mutableMapOf<SocialPlatform, String>()
            for (platform in platforms) {
                val resDoc = resultsRef.document()
                resultIds[platform] = resDoc.id
                batch.set(
                    resDoc,
                    buildCreateMap(
                        listOf(
                            "userId" to uid,
                            "jobId" to jobRef.id,
                            "draftId" to draftId,
                            "platform" to platform.name,
                            "status" to ResultStatus.PENDING.name,
                            "progressPercent" to 0L,
                            "retryCount" to 0L
                        )
                    )
                )
            }
            batch.commit().await()
            Result.success(jobRef.id to resultIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, jobRef.path)
            Result.failure(e)
        }
    }

    suspend fun updatePublishingResult(
        uid: String,
        resultId: String,
        status: ResultStatus,
        progressPercent: Long,
        externalPostId: String? = null,
        permalink: String? = null,
        errorCode: String? = null,
        errorMessage: String? = null,
        retryCount: Long = 0L
    ): Result<Unit> {
        val path = "users/$uid/publishing_results/$resultId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            val updates = LinkedHashMap<String, Any>()
            updates["status"] = status.name
            updates["progressPercent"] = progressPercent.coerceIn(0L, 100L)
            updates["retryCount"] = retryCount.coerceIn(0L, 10L)
            if (externalPostId != null) updates["externalPostId"] = externalPostId.take(128)
            if (permalink != null) updates["permalink"] = permalink.take(500)
            if (errorCode != null) updates["errorCode"] = errorCode.take(80)
            if (errorMessage != null) updates["errorMessage"] = errorMessage.take(500)
            updates["updatedAt"] = FieldValue.serverTimestamp()
            userDoc(uid).collection("publishing_results").document(resultId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePublishingJobStatus(uid: String, jobId: String, status: JobStatus): Result<Unit> {
        val path = "users/$uid/publishing_jobs/$jobId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("publishing_jobs").document(jobId).update(
                mapOf(
                    "overallStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun schedulePost(
        uid: String,
        draftId: String,
        platform: SocialPlatform,
        caption: String,
        mediaUri: String?,
        mediaType: MediaKind,
        scheduledForEpochMs: Long,
        executionMode: ExecutionMode,
        status: ScheduledStatus,
        statusNote: String?
    ): Result<String> {
        val ref = userDoc(uid).collection("scheduled_posts").document()
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            val safeMediaType = when (mediaType) {
                MediaKind.IMAGE, MediaKind.VIDEO, MediaKind.CAROUSEL, MediaKind.NONE -> mediaType.name
                MediaKind.REEL -> MediaKind.VIDEO.name
            }
            ref.set(
                buildCreateMap(
                    listOf(
                        "userId" to uid,
                        "draftId" to draftId,
                        "platform" to platform.name,
                        "caption" to caption.take(2200),
                        "mediaUri" to mediaUri?.take(600),
                        "mediaType" to safeMediaType,
                        "scheduledForEpochMs" to scheduledForEpochMs.coerceAtLeast(0L),
                        "executionMode" to executionMode.name,
                        "status" to status.name,
                        "statusNote" to statusNote?.take(300)
                    )
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun cancelScheduledPost(uid: String, scheduledId: String): Result<Unit> {
        val path = "users/$uid/scheduled_posts/$scheduledId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("scheduled_posts").document(scheduledId).update(
                mapOf(
                    "status" to ScheduledStatus.CANCELLED.name,
                    "statusNote" to "Cancelled by user",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addNotification(
        uid: String,
        platform: String,
        category: NotificationCategory,
        title: String,
        body: String,
        actionRoute: String? = null
    ): Result<Unit> {
        val ref = userDoc(uid).collection("notifications").document()
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            ref.set(
                buildCreateMap(
                    listOf(
                        "userId" to uid,
                        "platform" to platform,
                        "category" to category.name,
                        "title" to title.take(120),
                        "body" to body.take(500),
                        "read" to false,
                        "actionRoute" to actionRoute?.take(100)
                    )
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> {
        val path = "users/$uid/notifications/$notificationId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markCommentReplied(uid: String, commentId: String, replyText: String): Result<Unit> {
        val path = "users/$uid/comments/$commentId"
        return try {
            check(requireUserId() == uid) { "User mismatch" }
            userDoc(uid).collection("comments").document(commentId).update(
                mapOf(
                    "replied" to true,
                    "replyText" to replyText.take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
