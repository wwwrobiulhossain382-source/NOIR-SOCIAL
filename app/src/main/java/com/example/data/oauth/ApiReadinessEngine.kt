package com.example.data.oauth

import com.example.domain.model.CheckState
import com.example.domain.model.ConfigCheckItem
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.DeveloperApiConfig
import com.example.domain.model.PermissionStatus
import com.example.domain.model.PlatformCapabilitySummary
import com.example.domain.model.PlatformPermission
import com.example.domain.model.ReadinessReport
import com.example.domain.model.ReviewGuideTemplate
import com.example.domain.model.SocialPlatform

object ApiReadinessEngine {

    fun defaultPermissions(userId: String): List<PlatformPermission> {
        return listOf(
            // TikTok Official Scopes
            PlatformPermission(
                id = "tt_user_info_basic",
                userId = userId,
                platform = SocialPlatform.TIKTOK.name,
                scopeName = "user.info.basic",
                capabilityName = "TikTok Profile Identity",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = false,
                requiresBusinessVerification = false,
                rationale = "Reads authorized user avatar, display name, and open_id via Login Kit."
            ),
            PlatformPermission(
                id = "tt_user_info_stats",
                userId = userId,
                platform = SocialPlatform.TIKTOK.name,
                scopeName = "user.info.stats",
                capabilityName = "TikTok Follower & Likes Totals",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = false,
                rationale = "Displays follower_count, following_count, likes_count, and video_count."
            ),
            PlatformPermission(
                id = "tt_video_list",
                userId = userId,
                platform = SocialPlatform.TIKTOK.name,
                scopeName = "video.list",
                capabilityName = "Owned TikTok Videos & Embeds",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = false,
                rationale = "Lists the user's public TikTok videos, thumbnails, captions, and share links."
            ),
            PlatformPermission(
                id = "tt_video_upload",
                userId = userId,
                platform = SocialPlatform.TIKTOK.name,
                scopeName = "video.upload",
                capabilityName = "TikTok Draft Inbox Upload",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = false,
                rationale = "Uploads videos to the creator's TikTok inbox for final editing."
            ),
            PlatformPermission(
                id = "tt_video_publish",
                userId = userId,
                platform = SocialPlatform.TIKTOK.name,
                scopeName = "video.publish",
                capabilityName = "TikTok Direct Publishing",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = false,
                rationale = "Publishes videos/photos directly via TikTok Content Posting API (audited apps only)."
            ),
            PlatformPermission(
                id = "tt_video_manage",
                userId = userId,
                platform = SocialPlatform.TIKTOK.name,
                scopeName = "video.manage",
                capabilityName = "TikTok Post Management",
                status = PermissionStatus.UNAVAILABLE.name,
                requiresAppReview = true,
                requiresBusinessVerification = true,
                rationale = "Restricted TikTok scope; edit/delete only enabled if explicitly approved for your app."
            ),
            // Instagram Official Scopes (Instagram API with Instagram Login)
            PlatformPermission(
                id = "ig_business_basic",
                userId = userId,
                platform = SocialPlatform.INSTAGRAM.name,
                scopeName = "instagram_business_basic",
                capabilityName = "Instagram Professional Profile & Media",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = true,
                rationale = "Reads Professional account profile, follower counts, and owned media posts."
            ),
            PlatformPermission(
                id = "ig_content_publish",
                userId = userId,
                platform = SocialPlatform.INSTAGRAM.name,
                scopeName = "instagram_business_content_publish",
                capabilityName = "Instagram Photo, Carousel & Reels Publishing",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = true,
                rationale = "Publishes photos, videos, carousels, and Reels via official container API."
            ),
            PlatformPermission(
                id = "ig_manage_comments",
                userId = userId,
                platform = SocialPlatform.INSTAGRAM.name,
                scopeName = "instagram_business_manage_comments",
                capabilityName = "Instagram Comment Replies & Moderation",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = true,
                rationale = "Reads comments on owned Instagram media and posts replies."
            ),
            PlatformPermission(
                id = "ig_manage_messages",
                userId = userId,
                platform = SocialPlatform.INSTAGRAM.name,
                scopeName = "instagram_business_manage_messages",
                capabilityName = "Instagram Professional Messaging",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = true,
                rationale = "Reads and replies to Instagram Professional conversations via Messenger API."
            ),
            PlatformPermission(
                id = "ig_manage_insights",
                userId = userId,
                platform = SocialPlatform.INSTAGRAM.name,
                scopeName = "instagram_business_manage_insights",
                capabilityName = "Instagram Account & Media Insights",
                status = PermissionStatus.MISSING.name,
                requiresAppReview = true,
                requiresBusinessVerification = true,
                rationale = "Retrieves official reach, views, impressions, and engagement insights."
            )
        )
    }

    fun evaluateReadiness(
        config: DeveloperApiConfig,
        accounts: List<ConnectedAccount>,
        permissions: List<PlatformPermission>,
        backendReachable: Boolean?,
        backendStatusMessage: String
    ): ReadinessReport {
        val ttAccount = accounts.firstOrNull { it.platformEnum() == SocialPlatform.TIKTOK }
        val igAccount = accounts.firstOrNull { it.platformEnum() == SocialPlatform.INSTAGRAM }

        val checkItems = listOf(
            ConfigCheckItem(
                id = "chk_tiktok_key",
                platform = "TikTok",
                title = "TikTok Client Key",
                detail = if (config.hasTikTokClientKey) {
                    "Configured (${config.tiktokClientKey.take(6)}...)"
                } else {
                    "Missing public TikTok Login Kit Client Key."
                },
                state = if (config.hasTikTokClientKey) CheckState.CONFIGURED else CheckState.MISSING,
                actionHint = "Add Client Key from TikTok Developer Portal -> Manage Apps."
            ),
            ConfigCheckItem(
                id = "chk_ig_app_id",
                platform = "Instagram",
                title = "Instagram App ID",
                detail = if (config.hasInstagramAppId) {
                    "Configured (${config.instagramAppId.take(6)}...)"
                } else {
                    "Missing Meta Instagram App ID for Instagram Login."
                },
                state = if (config.hasInstagramAppId) CheckState.CONFIGURED else CheckState.MISSING,
                actionHint = "Add Instagram App ID from Meta App Dashboard -> Instagram API setup."
            ),
            ConfigCheckItem(
                id = "chk_backend_url",
                platform = "Security Backend",
                title = "HTTPS OAuth & Publishing Proxy",
                detail = if (config.hasValidBackendUrl) {
                    "Configured: ${config.backendBaseUrl}"
                } else {
                    "Missing HTTPS backend URL. Client secrets must never live in the APK."
                },
                state = if (config.hasValidBackendUrl) CheckState.CONFIGURED else CheckState.MISSING,
                actionHint = "Deploy /backend-reference Cloud Functions and enter its HTTPS base URL."
            ),
            ConfigCheckItem(
                id = "chk_tt_conn",
                platform = "TikTok",
                title = "TikTok Account Authorization",
                detail = ttAccount?.statusEnum()?.label ?: "Not connected",
                state = when (ttAccount?.statusEnum()) {
                    ConnectionStatus.CONNECTED -> CheckState.CONFIGURED
                    ConnectionStatus.EXPIRED, ConnectionStatus.REVOKED -> CheckState.ACTION_REQUIRED
                    else -> CheckState.MISSING
                },
                actionHint = "Authorize via official TikTok Login Kit once Client Key & Backend are active."
            ),
            ConfigCheckItem(
                id = "chk_ig_conn",
                platform = "Instagram",
                title = "Instagram Professional Account",
                detail = igAccount?.statusEnum()?.label ?: "Not connected",
                state = when (igAccount?.statusEnum()) {
                    ConnectionStatus.CONNECTED -> CheckState.CONFIGURED
                    ConnectionStatus.EXPIRED, ConnectionStatus.REVOKED -> CheckState.ACTION_REQUIRED
                    else -> CheckState.MISSING
                },
                actionHint = "Connect an Instagram Business or Creator account (Personal accounts lack Insights & Publishing APIs)."
            )
        )

        fun isGranted(platform: SocialPlatform, scope: String): Boolean {
            return permissions.any {
                it.platformEnum() == platform &&
                    it.scopeName == scope &&
                    it.statusEnum() == PermissionStatus.GRANTED
            }
        }

        val capabilities = PlatformCapabilitySummary(
            tiktokProfileRead = isGranted(SocialPlatform.TIKTOK, "user.info.basic"),
            tiktokVideoList = isGranted(SocialPlatform.TIKTOK, "video.list"),
            tiktokVideoPublish = isGranted(SocialPlatform.TIKTOK, "video.publish") || isGranted(SocialPlatform.TIKTOK, "video.upload"),
            tiktokVideoManage = isGranted(SocialPlatform.TIKTOK, "video.manage"),
            tiktokMessagingSupportedByOfficialApi = false,
            instagramProfileRead = isGranted(SocialPlatform.INSTAGRAM, "instagram_business_basic"),
            instagramContentPublish = isGranted(SocialPlatform.INSTAGRAM, "instagram_business_content_publish"),
            instagramCommentManage = isGranted(SocialPlatform.INSTAGRAM, "instagram_business_manage_comments"),
            instagramMessaging = isGranted(SocialPlatform.INSTAGRAM, "instagram_business_manage_messages"),
            instagramInsights = isGranted(SocialPlatform.INSTAGRAM, "instagram_business_manage_insights")
        )

        val ttHttpsCallback = if (config.hasValidBackendUrl) {
            "${config.backendBaseUrl}/oauth/tiktok/callback"
        } else {
            "https://<your-cloud-function-host>/oauth/tiktok/callback"
        }
        val igHttpsCallback = if (config.hasValidBackendUrl) {
            "${config.backendBaseUrl}/oauth/instagram/callback"
        } else {
            "https://<your-cloud-function-host>/oauth/instagram/callback"
        }

        val reviewGuides = listOf(
            ReviewGuideTemplate(
                platform = SocialPlatform.TIKTOK,
                portalUrl = "https://developers.tiktok.com/",
                appSummaryCopy = "Noir Social is a creator publishing and analytics workbench that lets authenticated TikTok creators connect their account via Login Kit, review their own video performance, and publish original videos/photos with explicit creator privacy and interaction controls.",
                callbackUrls = listOf(
                    OAuthManager.TIKTOK_CALLBACK_APP_URI,
                    ttHttpsCallback
                ),
                scopeJustifications = listOf(
                    "user.info.basic" to "Used to display the creator's authorized avatar and display name in the Noir Social profile card.",
                    "user.info.stats" to "Used to display follower, following, and total video statistics inside the creator Analytics dashboard.",
                    "video.list" to "Used to list the creator's own videos, thumbnails, and engagement counts inside the Content Hub.",
                    "video.upload" to "Used to upload edited video drafts to the creator's TikTok inbox when chosen in Publishing Studio.",
                    "video.publish" to "Used to publish creator-approved videos directly to TikTok with explicit privacy, comment, duet, and stitch settings."
                ),
                setupSteps = listOf(
                    "Register a Developer Account at developers.tiktok.com and create a Production/Sandbox app.",
                    "Enable Login Kit and Content Posting API products.",
                    "Add the Redirect URI(s) above in Login Kit settings.",
                    "Copy your public Client Key into Noir Social Guided Setup, and deploy Client Secret only to your HTTPS backend.",
                    "Submit app screencast & scope justifications above for TikTok API Audit before enabling Direct Post for public users."
                )
            ),
            ReviewGuideTemplate(
                platform = SocialPlatform.INSTAGRAM,
                portalUrl = "https://developers.facebook.com/",
                appSummaryCopy = "Noir Social helps Instagram Business and Creator accounts manage their official presence from Android: scheduling and publishing Reels/photos, monitoring owned post insights, moderating comments, and responding to authorized direct messages.",
                callbackUrls = listOf(
                    OAuthManager.INSTAGRAM_CALLBACK_APP_URI,
                    igHttpsCallback
                ),
                scopeJustifications = listOf(
                    "instagram_business_basic" to "Used to authenticate the user's Instagram Professional account and display profile and owned media.",
                    "instagram_business_content_publish" to "Used to publish photos, videos, carousels, and Reels created in the Unified Publishing Studio.",
                    "instagram_business_manage_comments" to "Used to load comments on owned Instagram posts and send creator replies.",
                    "instagram_business_manage_messages" to "Used to power the Unified Inbox for authorized Instagram Professional Messaging threads.",
                    "instagram_business_manage_insights" to "Used to show official reach, impressions, views, and engagement trends in Analytics."
                ),
                setupSteps = listOf(
                    "Create an App in Meta Developer Dashboard and add 'Instagram API with Instagram Login'.",
                    "Configure the OAuth Redirect URI(s) and Webhook callback URL on your HTTPS backend.",
                    "Ensure your Instagram account is switched to Business or Creator (Personal consumer accounts cannot publish or access Insights).",
                    "Complete Meta Business Verification and submit App Review screencasts for each requested permission.",
                    "Enter your public Instagram App ID in Noir Social Guided Setup and keep App Secret strictly on your backend."
                )
            )
        )

        return ReadinessReport(
            config = config,
            checkItems = checkItems,
            tiktokOAuthReady = config.hasTikTokClientKey,
            instagramOAuthReady = config.hasInstagramAppId,
            backendReachable = backendReachable,
            backendStatusMessage = backendStatusMessage,
            capabilities = capabilities,
            tiktokCallbackAppUri = OAuthManager.TIKTOK_CALLBACK_APP_URI,
            instagramCallbackAppUri = OAuthManager.INSTAGRAM_CALLBACK_APP_URI,
            tiktokCallbackHttpsUri = ttHttpsCallback,
            instagramCallbackHttpsUri = igHttpsCallback,
            reviewGuides = reviewGuides
        )
    }
}
