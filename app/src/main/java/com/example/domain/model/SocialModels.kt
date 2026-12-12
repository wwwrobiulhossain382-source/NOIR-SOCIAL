package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SocialPlatform(val displayName: String) {
    TIKTOK("TikTok"),
    INSTAGRAM("Instagram")
}

enum class ThemePreference(val label: String) {
    SYSTEM("System"),
    DARK("Noir Dark"),
    LIGHT("Alabaster Light")
}

enum class ConnectionStatus(val label: String) {
    DISCONNECTED("Disconnected"),
    CONFIG_REQUIRED("Setup Required"),
    OAUTH_READY("Ready to Connect"),
    CONNECTED("Connected"),
    EXPIRED("Token Expired"),
    REVOKED("Access Revoked")
}

enum class AccountType(val label: String) {
    CREATOR("Creator"),
    BUSINESS("Business"),
    PERSONAL("Personal"),
    UNSPECIFIED("Not Synced")
}

enum class TokenState(val label: String) {
    NOT_AUTHORIZED("Not Authorized"),
    PENDING_EXCHANGE("Pending Backend Exchange"),
    ACTIVE_BACKEND("Active (Backend Managed)"),
    EXPIRED("Expired"),
    REVOKED("Revoked")
}

enum class PermissionStatus(val label: String) {
    GRANTED("Granted"),
    MISSING("Missing"),
    PENDING_REVIEW("Pending App Review"),
    EXPIRED("Expired"),
    UNAVAILABLE("Unavailable")
}

enum class MediaKind {
    IMAGE,
    VIDEO,
    CAROUSEL,
    REEL,
    NONE
}

enum class DraftStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    PUBLISHING("Publishing"),
    PARTIAL("Partial"),
    PUBLISHED("Published"),
    FAILED("Failed")
}

enum class JobStatus(val label: String) {
    QUEUED("Queued"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    PARTIAL_FAILURE("Partial Failure"),
    FAILED("Failed")
}

enum class ResultStatus(val label: String) {
    PENDING("Pending"),
    UPLOADING("Uploading"),
    PROCESSING("Processing"),
    PUBLISHED("Published"),
    FAILED("Failed"),
    BLOCKED_MISSING_SCOPE("Blocked (Missing Scope)")
}

enum class TikTokPrivacy(val apiValue: String, val label: String) {
    PUBLIC_TO_EVERYONE("PUBLIC_TO_EVERYONE", "Everyone"),
    MUTUAL_FOLLOW_FRIENDS("MUTUAL_FOLLOW_FRIENDS", "Friends"),
    SELF_ONLY("SELF_ONLY", "Only Me")
}

enum class ExecutionMode(val label: String) {
    BACKEND_TRIGGER("Backend Trigger"),
    REMINDER_ONLY("Reminder Only")
}

enum class ScheduledStatus(val label: String) {
    SCHEDULED("Scheduled"),
    EXECUTED("Executed"),
    CANCELLED("Cancelled"),
    BLOCKED("Blocked")
}

enum class AnalyticsPeriod(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

enum class NotificationCategory(val label: String) {
    PUBLISHING("Publishing"),
    PERMISSION("Permissions"),
    ENGAGEMENT("Engagement"),
    SYSTEM("System")
}

inline fun <reified T : Enum<T>> safeEnumValue(raw: String?, default: T): T {
    return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: default
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val preferredTheme: String = ThemePreference.DARK.name,
    val notificationsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val analyticsWindowDays: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun themePreference(): ThemePreference = safeEnumValue(preferredTheme, ThemePreference.DARK)
}

@Keep
@IgnoreExtraProperties
data class ConnectedAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = SocialPlatform.TIKTOK.name,
    val connectionStatus: String = ConnectionStatus.CONFIG_REQUIRED.name,
    val externalAccountId: String? = null,
    val handle: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val bio: String? = null,
    val accountType: String = AccountType.UNSPECIFIED.name,
    val followerCount: Long = 0L,
    val followingCount: Long = 0L,
    val mediaCount: Long = 0L,
    val lastError: String? = null,
    val lastSyncedEpochMs: Long? = null,
    val tokenExpiresEpochMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.TIKTOK)
    fun statusEnum(): ConnectionStatus = safeEnumValue(connectionStatus, ConnectionStatus.CONFIG_REQUIRED)
    fun accountTypeEnum(): AccountType = safeEnumValue(accountType, AccountType.UNSPECIFIED)
}

@Keep
@IgnoreExtraProperties
data class OAuthTokenRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val accountId: String = "",
    val platform: String = SocialPlatform.TIKTOK.name,
    val tokenState: String = TokenState.NOT_AUTHORIZED.name,
    val backendManaged: Boolean = true,
    val refreshSupported: Boolean = true,
    val expiresAtEpochMs: Long = 0L,
    val scopeSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.TIKTOK)
    fun stateEnum(): TokenState = safeEnumValue(tokenState, TokenState.NOT_AUTHORIZED)
}

@Keep
@IgnoreExtraProperties
data class PlatformPermission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = SocialPlatform.TIKTOK.name,
    val scopeName: String = "",
    val capabilityName: String = "",
    val status: String = PermissionStatus.MISSING.name,
    val requiresAppReview: Boolean = true,
    val requiresBusinessVerification: Boolean = false,
    val rationale: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.TIKTOK)
    fun statusEnum(): PermissionStatus = safeEnumValue(status, PermissionStatus.MISSING)
}

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = SocialPlatform.TIKTOK.name,
    val externalPostId: String = "",
    val permalink: String? = null,
    val caption: String = "",
    val mediaType: String = MediaKind.VIDEO.name,
    val thumbnailUrl: String? = null,
    val publishedAtIso: String? = null,
    val likeCount: Long = 0L,
    val commentCount: Long = 0L,
    val shareCount: Long = 0L,
    val viewCount: Long = 0L,
    val reachCount: Long = 0L,
    val metricsAvailable: Boolean = false,
    val syncSource: String = "official_api",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.TIKTOK)
    fun mediaKind(): MediaKind = safeEnumValue(mediaType, MediaKind.VIDEO)
}

@Keep
@IgnoreExtraProperties
data class PostDraft(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val captionTikTok: String = "",
    val captionInstagram: String = "",
    val hashtags: String = "",
    val targetPlatforms: List<String> = listOf(SocialPlatform.TIKTOK.name),
    val mediaUri: String? = null,
    val mediaType: String = MediaKind.NONE.name,
    val mediaMimeType: String? = null,
    val mediaDurationMs: Long? = null,
    val mediaSizeBytes: Long? = null,
    val tiktokPrivacy: String = TikTokPrivacy.SELF_ONLY.name,
    val allowComments: Boolean = true,
    val allowDuet: Boolean = true,
    val allowStitch: Boolean = true,
    val shareToFeed: Boolean = true,
    val publishAsReel: Boolean = true,
    val status: String = DraftStatus.DRAFT.name,
    val scheduledForEpochMs: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): DraftStatus = safeEnumValue(status, DraftStatus.DRAFT)
    fun mediaKind(): MediaKind = safeEnumValue(mediaType, MediaKind.NONE)
    fun privacyEnum(): TikTokPrivacy = safeEnumValue(tiktokPrivacy, TikTokPrivacy.SELF_ONLY)
}

@Keep
@IgnoreExtraProperties
data class PublishingJob(
    @DocumentId val id: String = "",
    val userId: String = "",
    val draftId: String = "",
    val idempotencyKey: String = "",
    val targetPlatforms: List<String> = emptyList(),
    val overallStatus: String = JobStatus.QUEUED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): JobStatus = safeEnumValue(overallStatus, JobStatus.QUEUED)
}

@Keep
@IgnoreExtraProperties
data class PublishingResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val jobId: String = "",
    val draftId: String = "",
    val platform: String = SocialPlatform.TIKTOK.name,
    val status: String = ResultStatus.PENDING.name,
    val progressPercent: Long = 0L,
    val externalPostId: String? = null,
    val permalink: String? = null,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val retryCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.TIKTOK)
    fun statusEnum(): ResultStatus = safeEnumValue(status, ResultStatus.PENDING)
}

@Keep
@IgnoreExtraProperties
data class SocialComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val externalCommentId: String = "",
    val postExternalId: String = "",
    val authorHandle: String = "",
    val text: String = "",
    val timestampIso: String? = null,
    val canReply: Boolean = false,
    val replied: Boolean = false,
    val replyText: String? = null,
    val hidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.INSTAGRAM)
}

@Keep
@IgnoreExtraProperties
data class InboxConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val externalThreadId: String = "",
    val participantHandle: String = "",
    val participantName: String = "",
    val lastMessagePreview: String = "",
    val unreadCount: Long = 0L,
    val status: String = "ACTIVE",
    val lastMessageAtIso: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.INSTAGRAM)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "SYSTEM",
    val category: String = NotificationCategory.SYSTEM.name,
    val title: String = "",
    val body: String = "",
    val read: Boolean = false,
    val actionRoute: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun categoryEnum(): NotificationCategory = safeEnumValue(category, NotificationCategory.SYSTEM)
}

@Keep
@IgnoreExtraProperties
data class AnalyticsSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val platform: String = "COMBINED",
    val period: String = AnalyticsPeriod.DAILY.name,
    val dateLabel: String = "",
    val followers: Long = 0L,
    val reach: Long = 0L,
    val impressions: Long = 0L,
    val views: Long = 0L,
    val engagement: Long = 0L,
    val commentsCount: Long = 0L,
    val postsCount: Long = 0L,
    val dataAvailable: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun periodEnum(): AnalyticsPeriod = safeEnumValue(period, AnalyticsPeriod.DAILY)
}

@Keep
@IgnoreExtraProperties
data class MediaFileItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localUri: String = "",
    val displayName: String = "",
    val mimeType: String = "image/jpeg",
    val mediaType: String = MediaKind.IMAGE.name,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val width: Long = 0L,
    val height: Long = 0L,
    val tag: String? = null,
    val reusedCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun mediaKind(): MediaKind = safeEnumValue(mediaType, MediaKind.IMAGE)
}

@Keep
@IgnoreExtraProperties
data class ScheduledPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val draftId: String = "",
    val platform: String = SocialPlatform.INSTAGRAM.name,
    val caption: String = "",
    val mediaUri: String? = null,
    val mediaType: String = MediaKind.IMAGE.name,
    val scheduledForEpochMs: Long = 0L,
    val executionMode: String = ExecutionMode.REMINDER_ONLY.name,
    val status: String = ScheduledStatus.SCHEDULED.name,
    val statusNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun platformEnum(): SocialPlatform = safeEnumValue(platform, SocialPlatform.INSTAGRAM)
    fun modeEnum(): ExecutionMode = safeEnumValue(executionMode, ExecutionMode.REMINDER_ONLY)
    fun statusEnum(): ScheduledStatus = safeEnumValue(status, ScheduledStatus.SCHEDULED)
}

fun buildCreateMap(pairs: List<Pair<String, Any?>>): Map<String, Any> {
    val map = LinkedHashMap<String, Any>()
    for ((key, value) in pairs) {
        if (value != null) {
            map[key] = value
        }
    }
    map["createdAt"] = FieldValue.serverTimestamp()
    map["updatedAt"] = FieldValue.serverTimestamp()
    return map
}
