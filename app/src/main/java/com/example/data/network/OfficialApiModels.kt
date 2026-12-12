package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ---------------- Official TikTok Open API v2 DTOs ----------------

@JsonClass(generateAdapter = true)
data class TikTokApiError(
    val code: String = "",
    val message: String = "",
    @Json(name = "log_id") val logId: String? = null
)

@JsonClass(generateAdapter = true)
data class TikTokUser(
    @Json(name = "open_id") val openId: String = "",
    @Json(name = "union_id") val unionId: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "display_name") val displayName: String = "",
    @Json(name = "bio_description") val bioDescription: String? = null,
    @Json(name = "profile_deep_link") val profileDeepLink: String? = null,
    @Json(name = "is_verified") val verified: Boolean? = null,
    @Json(name = "follower_count") val followerCount: Long? = null,
    @Json(name = "following_count") val followingCount: Long? = null,
    @Json(name = "likes_count") val likesCount: Long? = null,
    @Json(name = "video_count") val videoCount: Long? = null
)

@JsonClass(generateAdapter = true)
data class TikTokUserInfoData(
    val user: TikTokUser? = null
)

@JsonClass(generateAdapter = true)
data class TikTokUserInfoResponse(
    val data: TikTokUserInfoData? = null,
    val error: TikTokApiError? = null
)

@JsonClass(generateAdapter = true)
data class TikTokVideoListRequest(
    val cursor: Long? = null,
    @Json(name = "max_count") val maxCount: Int = 20
)

@JsonClass(generateAdapter = true)
data class TikTokVideoItem(
    val id: String = "",
    val title: String? = null,
    @Json(name = "video_description") val videoDescription: String? = null,
    val duration: Long? = null,
    @Json(name = "cover_image_url") val coverImageUrl: String? = null,
    @Json(name = "share_url") val shareUrl: String? = null,
    @Json(name = "embed_link") val embedLink: String? = null,
    @Json(name = "create_time") val createTime: Long? = null,
    @Json(name = "like_count") val likeCount: Long? = null,
    @Json(name = "comment_count") val commentCount: Long? = null,
    @Json(name = "share_count") val shareCount: Long? = null,
    @Json(name = "view_count") val viewCount: Long? = null
)

@JsonClass(generateAdapter = true)
data class TikTokVideoListData(
    val videos: List<TikTokVideoItem> = emptyList(),
    val cursor: Long? = null,
    @Json(name = "has_more") val hasMore: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TikTokVideoListResponse(
    val data: TikTokVideoListData? = null,
    val error: TikTokApiError? = null
)

@JsonClass(generateAdapter = true)
data class TikTokCreatorInfoData(
    @Json(name = "creator_username") val creatorUsername: String? = null,
    @Json(name = "creator_nickname") val creatorNickname: String? = null,
    @Json(name = "privacy_level_options") val privacyLevelOptions: List<String> = emptyList(),
    @Json(name = "comment_disabled") val commentDisabled: Boolean = false,
    @Json(name = "duet_disabled") val duetDisabled: Boolean = false,
    @Json(name = "stitch_disabled") val stitchDisabled: Boolean = false,
    @Json(name = "max_video_post_duration_sec") val maxVideoPostDurationSec: Long = 600L
)

@JsonClass(generateAdapter = true)
data class TikTokCreatorInfoResponse(
    val data: TikTokCreatorInfoData? = null,
    val error: TikTokApiError? = null
)

@JsonClass(generateAdapter = true)
data class TikTokPostInfo(
    val title: String = "",
    @Json(name = "privacy_level") val privacyLevel: String = "SELF_ONLY",
    @Json(name = "disable_duet") val disableDuet: Boolean = false,
    @Json(name = "disable_comment") val disableComment: Boolean = false,
    @Json(name = "disable_stitch") val disableStitch: Boolean = false,
    @Json(name = "video_cover_timestamp_ms") val videoCoverTimestampMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class TikTokSourceInfo(
    val source: String = "FILE_UPLOAD",
    @Json(name = "video_size") val videoSize: Long? = null,
    @Json(name = "chunk_size") val chunkSize: Long? = null,
    @Json(name = "total_chunk_count") val totalChunkCount: Int? = null,
    @Json(name = "video_url") val videoUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class TikTokVideoPublishInitRequest(
    @Json(name = "post_info") val postInfo: TikTokPostInfo,
    @Json(name = "source_info") val sourceInfo: TikTokSourceInfo
)

@JsonClass(generateAdapter = true)
data class TikTokPublishInitData(
    @Json(name = "publish_id") val publishId: String = "",
    @Json(name = "upload_url") val uploadUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class TikTokPublishInitResponse(
    val data: TikTokPublishInitData? = null,
    val error: TikTokApiError? = null
)

@JsonClass(generateAdapter = true)
data class TikTokPublishStatusRequest(
    @Json(name = "publish_id") val publishId: String
)

@JsonClass(generateAdapter = true)
data class TikTokPublishStatusData(
    val status: String = "",
    @Json(name = "fail_reason") val failReason: String? = null,
    @Json(name = "publicaly_available_post_id") val publiclyAvailablePostId: List<Long>? = null
)

@JsonClass(generateAdapter = true)
data class TikTokPublishStatusResponse(
    val data: TikTokPublishStatusData? = null,
    val error: TikTokApiError? = null
)

// ---------------- Official Instagram Graph API v21 DTOs ----------------

@JsonClass(generateAdapter = true)
data class IgMeResponse(
    val id: String = "",
    @Json(name = "user_id") val userId: String? = null,
    val username: String = "",
    val name: String? = null,
    @Json(name = "account_type") val accountType: String? = null,
    @Json(name = "profile_picture_url") val profilePictureUrl: String? = null,
    val biography: String? = null,
    @Json(name = "followers_count") val followersCount: Long? = null,
    @Json(name = "follows_count") val followsCount: Long? = null,
    @Json(name = "media_count") val mediaCount: Long? = null
)

@JsonClass(generateAdapter = true)
data class IgMediaItem(
    val id: String = "",
    val caption: String? = null,
    @Json(name = "media_type") val mediaType: String = "IMAGE",
    @Json(name = "media_url") val mediaUrl: String? = null,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    val permalink: String? = null,
    val timestamp: String? = null,
    @Json(name = "like_count") val likeCount: Long? = null,
    @Json(name = "comments_count") val commentsCount: Long? = null
)

@JsonClass(generateAdapter = true)
data class IgMediaListResponse(
    val data: List<IgMediaItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgCommentItem(
    val id: String = "",
    val text: String = "",
    val username: String? = null,
    val timestamp: String? = null,
    @Json(name = "like_count") val likeCount: Long? = null
)

@JsonClass(generateAdapter = true)
data class IgCommentsResponse(
    val data: List<IgCommentItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgReplyResponse(
    val id: String = ""
)

@JsonClass(generateAdapter = true)
data class IgInsightValue(
    val value: Long? = null
)

@JsonClass(generateAdapter = true)
data class IgInsightMetric(
    val name: String = "",
    val period: String? = null,
    val values: List<IgInsightValue> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgInsightsResponse(
    val data: List<IgInsightMetric> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgConversationParticipant(
    val id: String = "",
    val username: String? = null,
    val name: String? = null
)

@JsonClass(generateAdapter = true)
data class IgParticipantsWrapper(
    val data: List<IgConversationParticipant> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgConversationItem(
    val id: String = "",
    @Json(name = "updated_time") val updatedTime: String? = null,
    val participants: IgParticipantsWrapper? = null
)

@JsonClass(generateAdapter = true)
data class IgConversationsResponse(
    val data: List<IgConversationItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class IgContainerResponse(
    val id: String = "",
    @Json(name = "status_code") val statusCode: String? = null
)

// ---------------- Noir Backend Secure Proxy DTOs ----------------

@JsonClass(generateAdapter = true)
data class BackendHealthResponse(
    val ok: Boolean = false,
    val version: String? = null,
    @Json(name = "tiktok_configured") val tiktokConfigured: Boolean = false,
    @Json(name = "instagram_configured") val instagramConfigured: Boolean = false
)

@JsonClass(generateAdapter = true)
data class BackendOAuthExchangeRequest(
    val platform: String,
    val code: String,
    @Json(name = "code_verifier") val codeVerifier: String,
    @Json(name = "redirect_uri") val redirectUri: String
)

@JsonClass(generateAdapter = true)
data class BackendOAuthExchangeResponse(
    val success: Boolean = false,
    @Json(name = "account_id") val accountId: String? = null,
    val handle: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "account_type") val accountType: String? = null,
    @Json(name = "granted_scopes") val grantedScopes: List<String> = emptyList(),
    @Json(name = "expires_at_epoch_ms") val expiresAtEpochMs: Long = 0L,
    val error: String? = null
)

@JsonClass(generateAdapter = true)
data class BackendPlatformActionRequest(
    val platform: String,
    val action: String,
    val payload: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class BackendActionResponse(
    val success: Boolean = false,
    val message: String? = null,
    @Json(name = "external_id") val externalId: String? = null,
    val permalink: String? = null,
    val error: String? = null
)
