package com.example.data.repository

import com.example.data.local.PendingOAuthSession
import com.example.data.network.BackendOAuthExchangeRequest
import com.example.data.network.BackendPlatformActionRequest
import com.example.data.network.NetworkClientFactory
import com.example.domain.model.AccountType
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.DeveloperApiConfig
import com.example.domain.model.DraftStatus
import com.example.domain.model.JobStatus
import com.example.domain.model.NotificationCategory
import com.example.domain.model.PermissionStatus
import com.example.domain.model.PlatformPermission
import com.example.domain.model.PostDraft
import com.example.domain.model.PublishingResult
import com.example.domain.model.ResultStatus
import com.example.domain.model.SocialPlatform
import com.example.domain.model.TokenState
import com.example.domain.model.safeEnumValue
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class BackendHealthCheckResult(
    val reachable: Boolean,
    val message: String,
    val tiktokConfigured: Boolean = false,
    val instagramConfigured: Boolean = false
)

class SocialIntegrationRepository(
    private val firestoreRepo: NoirFirestoreRepository
) {
    private suspend fun getFirebaseBearerToken(): String {
        val user = Firebase.auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google first.")
        val tokenResult = user.getIdToken(false).await()
        val token = tokenResult.token
            ?: throw IllegalStateException("Unable to retrieve Firebase ID token.")
        return "Bearer $token"
    }

    suspend fun checkBackendHealth(config: DeveloperApiConfig): BackendHealthCheckResult {
        if (!config.hasValidBackendUrl) {
            return BackendHealthCheckResult(
                reachable = false,
                message = "HTTPS Backend URL not configured yet."
            )
        }
        val api = NetworkClientFactory.createBackendApi(config.backendBaseUrl)
            ?: return BackendHealthCheckResult(
                reachable = false,
                message = "Backend URL must use HTTPS (e.g., https://your-service.run.app)."
            )
        return try {
            val response = api.checkHealth()
            if (response.isSuccessful && response.body()?.ok == true) {
                val body = response.body()!!
                BackendHealthCheckResult(
                    reachable = true,
                    message = "Connected to backend v${body.version ?: "1.0"}",
                    tiktokConfigured = body.tiktokConfigured,
                    instagramConfigured = body.instagramConfigured
                )
            } else {
                BackendHealthCheckResult(
                    reachable = false,
                    message = "Backend responded with HTTP ${response.code()}."
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BackendHealthCheckResult(
                reachable = false,
                message = "Backend unreachable: ${e.localizedMessage ?: "network error"}"
            )
        }
    }

    suspend fun completeOAuthCallback(
        uid: String,
        platform: SocialPlatform,
        code: String,
        state: String,
        pendingSession: PendingOAuthSession?,
        config: DeveloperApiConfig,
        permissions: List<PlatformPermission>
    ): Result<String> {
        if (pendingSession == null || pendingSession.platform != platform || pendingSession.state != state) {
            return Result.failure(IllegalStateException("OAuth state validation failed. Please restart authorization."))
        }

        val accountId = if (platform == SocialPlatform.TIKTOK) "tiktok_primary" else "instagram_primary"
        val tokenId = if (platform == SocialPlatform.TIKTOK) "tok_tiktok_primary" else "tok_instagram_primary"

        if (!config.hasValidBackendUrl) {
            // Record pending state honestly without faking connected tokens
            firestoreRepo.updateOAuthTokenRecord(
                uid = uid,
                tokenId = tokenId,
                state = TokenState.PENDING_EXCHANGE,
                expiresAtEpochMs = 0L,
                scopeSummary = "Authorization code received; HTTPS backend required to exchange token securely."
            )
            firestoreRepo.updateAccountConnection(
                uid = uid,
                accountId = accountId,
                status = ConnectionStatus.CONFIG_REQUIRED,
                handle = "",
                displayName = "${platform.displayName} (Backend Required)",
                accountType = AccountType.UNSPECIFIED,
                externalAccountId = null,
                avatarUrl = null,
                bio = null,
                followerCount = 0L,
                followingCount = 0L,
                mediaCount = 0L,
                lastError = "Configure HTTPS OAuth backend to exchange authorization code without storing client secrets in APK.",
                tokenExpiresEpochMs = null
            )
            return Result.failure(
                IllegalStateException("Authorization code received, but HTTPS backend is not configured to exchange tokens securely.")
            )
        }

        val backendApi = NetworkClientFactory.createBackendApi(config.backendBaseUrl)
            ?: return Result.failure(IllegalStateException("Invalid HTTPS backend URL."))

        return try {
            val bearer = getFirebaseBearerToken()
            val response = backendApi.exchangeOAuthCode(
                firebaseBearerToken = bearer,
                request = BackendOAuthExchangeRequest(
                    platform = platform.name,
                    code = code,
                    codeVerifier = pendingSession.codeVerifier,
                    redirectUri = pendingSession.redirectUri
                )
            )
            val body = response.body()
            if (!response.isSuccessful || body == null || !body.success) {
                val msg = body?.error ?: "OAuth token exchange failed (HTTP ${response.code()})."
                firestoreRepo.updateAccountConnection(
                    uid = uid,
                    accountId = accountId,
                    status = ConnectionStatus.EXPIRED,
                    handle = "",
                    displayName = "${platform.displayName} Auth Failed",
                    accountType = AccountType.UNSPECIFIED,
                    externalAccountId = null,
                    avatarUrl = null,
                    bio = null,
                    followerCount = 0L,
                    followingCount = 0L,
                    mediaCount = 0L,
                    lastError = msg,
                    tokenExpiresEpochMs = null
                )
                return Result.failure(IllegalStateException(msg))
            }

            val accountType = safeEnumValue(body.accountType, AccountType.CREATOR)
            firestoreRepo.updateAccountConnection(
                uid = uid,
                accountId = accountId,
                status = ConnectionStatus.CONNECTED,
                handle = body.handle.orEmpty(),
                displayName = body.displayName ?: "${platform.displayName} Account",
                accountType = accountType,
                externalAccountId = body.accountId,
                avatarUrl = body.avatarUrl,
                bio = null,
                followerCount = 0L,
                followingCount = 0L,
                mediaCount = 0L,
                lastError = null,
                tokenExpiresEpochMs = body.expiresAtEpochMs
            )
            firestoreRepo.updateOAuthTokenRecord(
                uid = uid,
                tokenId = tokenId,
                state = TokenState.ACTIVE_BACKEND,
                expiresAtEpochMs = body.expiresAtEpochMs,
                scopeSummary = body.grantedScopes.joinToString(", ").ifBlank { "Authorized" }
            )

            // Activate granted permissions based on real returned scopes
            val grantedSet = body.grantedScopes.toSet()
            permissions.filter { it.platformEnum() == platform }.forEach { perm ->
                if (perm.scopeName in grantedSet) {
                    firestoreRepo.updatePermissionStatus(uid, perm.id, PermissionStatus.GRANTED)
                }
            }

            firestoreRepo.addNotification(
                uid = uid,
                platform = platform.name,
                category = NotificationCategory.PERMISSION,
                title = "${platform.displayName} Connected",
                body = "Authorized ${body.handle.orEmpty()} with ${body.grantedScopes.size} scope(s).",
                actionRoute = if (platform == SocialPlatform.TIKTOK) "account_tiktok" else "account_instagram"
            )
            Result.success("${platform.displayName} account connected.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun disconnectAccount(
        uid: String,
        platform: SocialPlatform,
        config: DeveloperApiConfig,
        permissions: List<PlatformPermission>
    ): Result<Unit> {
        val accountId = if (platform == SocialPlatform.TIKTOK) "tiktok_primary" else "instagram_primary"
        val tokenId = if (platform == SocialPlatform.TIKTOK) "tok_tiktok_primary" else "tok_instagram_primary"

        return try {
            if (config.hasValidBackendUrl) {
                NetworkClientFactory.createBackendApi(config.backendBaseUrl)?.let { api ->
                    runCatching {
                        val bearer = getFirebaseBearerToken()
                        api.revokePlatformToken(
                            bearer,
                            BackendPlatformActionRequest(platform = platform.name, action = "REVOKE")
                        )
                    }
                }
            }
            firestoreRepo.updateAccountConnection(
                uid = uid,
                accountId = accountId,
                status = ConnectionStatus.DISCONNECTED,
                handle = "",
                displayName = "${platform.displayName} Official Account",
                accountType = AccountType.UNSPECIFIED,
                externalAccountId = null,
                avatarUrl = null,
                bio = null,
                followerCount = 0L,
                followingCount = 0L,
                mediaCount = 0L,
                lastError = null,
                tokenExpiresEpochMs = 0L
            )
            firestoreRepo.updateOAuthTokenRecord(
                uid = uid,
                tokenId = tokenId,
                state = TokenState.REVOKED,
                expiresAtEpochMs = 0L,
                scopeSummary = "Disconnected by user"
            )
            permissions.filter { it.platformEnum() == platform }.forEach { perm ->
                if (perm.statusEnum() == PermissionStatus.GRANTED) {
                    firestoreRepo.updatePermissionStatus(uid, perm.id, PermissionStatus.MISSING)
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncPlatformData(
        uid: String,
        platform: SocialPlatform,
        config: DeveloperApiConfig
    ): Result<String> {
        if (!config.hasValidBackendUrl) {
            return Result.failure(
                IllegalStateException("Configure your HTTPS backend proxy in Guided API Setup to sync live ${platform.displayName} data.")
            )
        }
        val api = NetworkClientFactory.createBackendApi(config.backendBaseUrl)
            ?: return Result.failure(IllegalStateException("Invalid HTTPS backend URL."))

        return try {
            val bearer = getFirebaseBearerToken()
            val resp = api.triggerAccountSync(
                bearer,
                BackendPlatformActionRequest(platform = platform.name, action = "SYNC_ALL")
            )
            val body = resp.body()
            if (resp.isSuccessful && body?.success == true) {
                Result.success(body.message ?: "${platform.displayName} synced from official API.")
            } else {
                Result.failure(IllegalStateException(body?.error ?: "Sync failed (HTTP ${resp.code()})."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun executeCrossPlatformPublish(
        uid: String,
        draft: PostDraft,
        platforms: List<SocialPlatform>,
        config: DeveloperApiConfig,
        permissions: List<PlatformPermission>
    ): Result<String> {
        val idempotencyKey = "pub_${draft.id}_${System.currentTimeMillis() / 5000L}"
        val jobCreation = firestoreRepo.createPublishingJobAndResults(
            uid = uid,
            draftId = draft.id,
            idempotencyKey = idempotencyKey,
            platforms = platforms
        ).getOrElse { return Result.failure(it) }

        val (jobId, resultIds) = jobCreation
        var successCount = 0
        var failureCount = 0

        for (platform in platforms) {
            val resultId = resultIds[platform] ?: continue
            val requiredScope = if (platform == SocialPlatform.TIKTOK) "video.publish" else "instagram_business_content_publish"
            val hasScope = permissions.any {
                it.platformEnum() == platform &&
                    (it.scopeName == requiredScope || (platform == SocialPlatform.TIKTOK && it.scopeName == "video.upload")) &&
                    it.statusEnum() == PermissionStatus.GRANTED
            }

            if (!hasScope) {
                failureCount++
                firestoreRepo.updatePublishingResult(
                    uid = uid,
                    resultId = resultId,
                    status = ResultStatus.BLOCKED_MISSING_SCOPE,
                    progressPercent = 0L,
                    errorCode = "MISSING_SCOPE",
                    errorMessage = "${platform.displayName} publishing requires granted $requiredScope scope and platform approval."
                )
                continue
            }

            if (!config.hasValidBackendUrl) {
                failureCount++
                firestoreRepo.updatePublishingResult(
                    uid = uid,
                    resultId = resultId,
                    status = ResultStatus.FAILED,
                    progressPercent = 0L,
                    errorCode = "BACKEND_UNCONFIGURED",
                    errorMessage = "HTTPS publishing backend URL is not configured."
                )
                continue
            }

            val api = NetworkClientFactory.createBackendApi(config.backendBaseUrl)
            if (api == null) {
                failureCount++
                firestoreRepo.updatePublishingResult(
                    uid = uid,
                    resultId = resultId,
                    status = ResultStatus.FAILED,
                    progressPercent = 0L,
                    errorCode = "INVALID_BACKEND_URL",
                    errorMessage = "Backend URL must use HTTPS."
                )
                continue
            }

            try {
                firestoreRepo.updatePublishingResult(
                    uid = uid,
                    resultId = resultId,
                    status = ResultStatus.UPLOADING,
                    progressPercent = 40L
                )
                val bearer = getFirebaseBearerToken()
                val caption = if (platform == SocialPlatform.TIKTOK) draft.captionTikTok else draft.captionInstagram
                val resp = api.executePublish(
                    bearer,
                    BackendPlatformActionRequest(
                        platform = platform.name,
                        action = "PUBLISH",
                        payload = mapOf(
                            "draft_id" to draft.id,
                            "idempotency_key" to idempotencyKey,
                            "caption" to "$caption ${draft.hashtags}".trim(),
                            "media_uri" to draft.mediaUri.orEmpty(),
                            "media_type" to draft.mediaType,
                            "tiktok_privacy" to draft.tiktokPrivacy,
                            "allow_comments" to draft.allowComments.toString(),
                            "allow_duet" to draft.allowDuet.toString(),
                            "allow_stitch" to draft.allowStitch.toString(),
                            "publish_as_reel" to draft.publishAsReel.toString(),
                            "share_to_feed" to draft.shareToFeed.toString()
                        )
                    )
                )
                val body = resp.body()
                if (resp.isSuccessful && body?.success == true) {
                    successCount++
                    firestoreRepo.updatePublishingResult(
                        uid = uid,
                        resultId = resultId,
                        status = ResultStatus.PUBLISHED,
                        progressPercent = 100L,
                        externalPostId = body.externalId,
                        permalink = body.permalink
                    )
                } else {
                    failureCount++
                    firestoreRepo.updatePublishingResult(
                        uid = uid,
                        resultId = resultId,
                        status = ResultStatus.FAILED,
                        progressPercent = 0L,
                        errorCode = "HTTP_${resp.code()}",
                        errorMessage = body?.error ?: "Platform publishing failed (HTTP ${resp.code()})."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failureCount++
                firestoreRepo.updatePublishingResult(
                    uid = uid,
                    resultId = resultId,
                    status = ResultStatus.FAILED,
                    progressPercent = 0L,
                    errorCode = "NETWORK_ERROR",
                    errorMessage = e.localizedMessage ?: "Network error during upload."
                )
            }
        }

        val overallStatus = when {
            successCount > 0 && failureCount == 0 -> JobStatus.COMPLETED
            successCount > 0 && failureCount > 0 -> JobStatus.PARTIAL_FAILURE
            else -> JobStatus.FAILED
        }
        firestoreRepo.updatePublishingJobStatus(uid, jobId, overallStatus)

        val draftStatus = when (overallStatus) {
            JobStatus.COMPLETED -> DraftStatus.PUBLISHED
            JobStatus.PARTIAL_FAILURE -> DraftStatus.PARTIAL
            else -> DraftStatus.FAILED
        }
        firestoreRepo.saveDraft(
            uid = uid,
            existingDraftId = draft.id,
            title = draft.title,
            captionTikTok = draft.captionTikTok,
            captionInstagram = draft.captionInstagram,
            hashtags = draft.hashtags,
            targetPlatforms = draft.targetPlatforms,
            mediaUri = draft.mediaUri,
            mediaType = draft.mediaKind(),
            mediaMimeType = draft.mediaMimeType,
            mediaDurationMs = draft.mediaDurationMs,
            mediaSizeBytes = draft.mediaSizeBytes,
            tiktokPrivacy = draft.privacyEnum(),
            allowComments = draft.allowComments,
            allowDuet = draft.allowDuet,
            allowStitch = draft.allowStitch,
            shareToFeed = draft.shareToFeed,
            publishAsReel = draft.publishAsReel,
            status = draftStatus,
            scheduledForEpochMs = draft.scheduledForEpochMs
        )

        return Result.success("Publishing finished: $successCount succeeded, $failureCount failed/blocked.")
    }

    suspend fun retryFailedResult(
        uid: String,
        result: PublishingResult,
        draft: PostDraft,
        config: DeveloperApiConfig,
        permissions: List<PlatformPermission>
    ): Result<String> {
        val platform = result.platformEnum()
        val nextRetry = (result.retryCount + 1L).coerceAtMost(10L)
        firestoreRepo.updatePublishingResult(
            uid = uid,
            resultId = result.id,
            status = ResultStatus.UPLOADING,
            progressPercent = 25L,
            retryCount = nextRetry
        )
        return executeCrossPlatformPublish(
            uid = uid,
            draft = draft,
            platforms = listOf(platform),
            config = config,
            permissions = permissions
        )
    }

    suspend fun replyToInstagramComment(
        uid: String,
        commentId: String,
        externalCommentId: String,
        replyText: String,
        config: DeveloperApiConfig,
        permissions: List<PlatformPermission>
    ): Result<Unit> {
        val hasScope = permissions.any {
            it.platformEnum() == SocialPlatform.INSTAGRAM &&
                it.scopeName == "instagram_business_manage_comments" &&
                it.statusEnum() == PermissionStatus.GRANTED
        }
        if (!hasScope) {
            return Result.failure(IllegalStateException("instagram_business_manage_comments permission is not granted."))
        }
        if (!config.hasValidBackendUrl) {
            return Result.failure(IllegalStateException("HTTPS backend required to send comment replies securely."))
        }
        val api = NetworkClientFactory.createBackendApi(config.backendBaseUrl)
            ?: return Result.failure(IllegalStateException("Invalid HTTPS backend URL."))

        return try {
            val bearer = getFirebaseBearerToken()
            val resp = api.sendCommentReply(
                bearer,
                BackendPlatformActionRequest(
                    platform = SocialPlatform.INSTAGRAM.name,
                    action = "COMMENT_REPLY",
                    payload = mapOf(
                        "external_comment_id" to externalCommentId,
                        "message" to replyText.trim().take(1000)
                    )
                )
            )
            if (resp.isSuccessful && resp.body()?.success == true) {
                firestoreRepo.markCommentReplied(uid, commentId, replyText.trim())
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException(resp.body()?.error ?: "Comment reply failed (HTTP ${resp.code()})."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendInstagramDirectReply(
        threadId: String,
        messageText: String,
        config: DeveloperApiConfig,
        permissions: List<PlatformPermission>
    ): Result<Unit> {
        val hasScope = permissions.any {
            it.platformEnum() == SocialPlatform.INSTAGRAM &&
                it.scopeName == "instagram_business_manage_messages" &&
                it.statusEnum() == PermissionStatus.GRANTED
        }
        if (!hasScope) {
            return Result.failure(IllegalStateException("instagram_business_manage_messages permission is not granted."))
        }
        if (!config.hasValidBackendUrl) {
            return Result.failure(IllegalStateException("HTTPS backend required for Instagram Professional Messaging."))
        }
        val api = NetworkClientFactory.createBackendApi(config.backendBaseUrl)
            ?: return Result.failure(IllegalStateException("Invalid HTTPS backend URL."))

        return try {
            val bearer = getFirebaseBearerToken()
            val resp = api.sendDirectMessage(
                bearer,
                BackendPlatformActionRequest(
                    platform = SocialPlatform.INSTAGRAM.name,
                    action = "SEND_DM",
                    payload = mapOf(
                        "thread_id" to threadId,
                        "message" to messageText.trim().take(1000)
                    )
                )
            )
            if (resp.isSuccessful && resp.body()?.success == true) {
                Result.success(Unit)
            } else {
                Result.failure(IllegalStateException(resp.body()?.error ?: "Message failed (HTTP ${resp.code()})."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
