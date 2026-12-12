package com.example.data.demo

import com.example.data.oauth.ApiReadinessEngine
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

/**
 * Self-contained local sandbox dataset used exclusively when the user opens
 * Noir Social in Full App Demo Mode (no account login / zero Firestore calls).
 */
object DemoDataFixtures {
    const val DEMO_USER_ID = "demo_sandbox_user"
    const val DEMO_DISPLAY_NAME = "Noir Demo Studio"
    const val DEMO_EMAIL = "Demo Sandbox (No Account Login)"

    private const val HERO_DRAWABLE_URI =
        "android.resource://com.aistudio.noirsocial.vkmqzp/drawable/img_noir_hero_banner_1797092706099"
    private const val STUDIO_DRAWABLE_URI =
        "android.resource://com.aistudio.noirsocial.vkmqzp/drawable/img_studio_empty_1797092706076"

    fun userProfile(): UserProfile = UserProfile(
        id = DEMO_USER_ID,
        userId = DEMO_USER_ID,
        displayName = DEMO_DISPLAY_NAME,
        email = DEMO_EMAIL,
        preferredTheme = ThemePreference.DARK.name,
        notificationsEnabled = true,
        hapticsEnabled = true,
        analyticsWindowDays = 30L
    )

    fun connectedAccounts(): List<ConnectedAccount> = listOf(
        ConnectedAccount(
            id = "tiktok_primary",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.TIKTOK.name,
            connectionStatus = ConnectionStatus.CONNECTED.name,
            externalAccountId = "tt_demo_open_8821",
            handle = "noir.studio.demo",
            displayName = "Noir Studio (Demo)",
            bio = "Behind-the-scenes lighting, sound design & creator workflows [Demo Sandbox]",
            accountType = AccountType.CREATOR.name,
            followerCount = 148_200L,
            followingCount = 312L,
            mediaCount = 86L,
            lastSyncedEpochMs = System.currentTimeMillis() - 900_000L
        ),
        ConnectedAccount(
            id = "instagram_primary",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            connectionStatus = ConnectionStatus.CONNECTED.name,
            externalAccountId = "ig_demo_biz_4410",
            handle = "noir.visuals.demo",
            displayName = "Noir Visuals Lab (Demo)",
            bio = "Editorial frames, Reels breakdowns & brand kits [Demo Sandbox]",
            accountType = AccountType.BUSINESS.name,
            followerCount = 92_600L,
            followingCount = 198L,
            mediaCount = 142L,
            lastSyncedEpochMs = System.currentTimeMillis() - 900_000L
        )
    )

    fun oauthTokens(): List<OAuthTokenRecord> = listOf(
        OAuthTokenRecord(
            id = "tok_tiktok_primary",
            userId = DEMO_USER_ID,
            accountId = "tiktok_primary",
            platform = SocialPlatform.TIKTOK.name,
            tokenState = TokenState.ACTIVE_BACKEND.name,
            backendManaged = true,
            refreshSupported = true,
            expiresAtEpochMs = System.currentTimeMillis() + 86_400_000L,
            scopeSummary = "Demo Sandbox: user.info.basic, user.info.stats, video.list, video.upload, video.publish"
        ),
        OAuthTokenRecord(
            id = "tok_instagram_primary",
            userId = DEMO_USER_ID,
            accountId = "instagram_primary",
            platform = SocialPlatform.INSTAGRAM.name,
            tokenState = TokenState.ACTIVE_BACKEND.name,
            backendManaged = true,
            refreshSupported = true,
            expiresAtEpochMs = System.currentTimeMillis() + 5_184_000_000L,
            scopeSummary = "Demo Sandbox: instagram_business_basic, content_publish, manage_comments, manage_messages, manage_insights"
        )
    )

    fun permissions(): List<PlatformPermission> =
        ApiReadinessEngine.defaultPermissions(DEMO_USER_ID).map { perm ->
            if (perm.scopeName == "video.manage") {
                perm.copy(status = PermissionStatus.UNAVAILABLE.name)
            } else {
                perm.copy(status = PermissionStatus.GRANTED.name)
            }
        }

    fun posts(): List<SocialPost> = listOf(
        SocialPost(
            id = "demo_tt_post_1",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.TIKTOK.name,
            externalPostId = "7391048291001",
            permalink = "https://www.tiktok.com/",
            caption = "3-point neon rim lighting setup for 60fps mobile Reels & TikTok clips #filmmaking #lighting",
            mediaType = MediaKind.VIDEO.name,
            thumbnailUrl = HERO_DRAWABLE_URI,
            publishedAtIso = "2026-12-10T18:20:00Z",
            likeCount = 14_820L,
            commentCount = 412L,
            shareCount = 965L,
            viewCount = 214_500L,
            reachCount = 189_300L,
            metricsAvailable = true,
            syncSource = "demo_sandbox"
        ),
        SocialPost(
            id = "demo_tt_post_2",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.TIKTOK.name,
            externalPostId = "7390512849202",
            permalink = "https://www.tiktok.com/",
            caption = "Color grading dark obsidian tones without crushing shadow detail #colorgrading #creatorstudio",
            mediaType = MediaKind.VIDEO.name,
            thumbnailUrl = STUDIO_DRAWABLE_URI,
            publishedAtIso = "2026-12-08T15:05:00Z",
            likeCount = 9_430L,
            commentCount = 219L,
            shareCount = 520L,
            viewCount = 128_900L,
            reachCount = 112_000L,
            metricsAvailable = true,
            syncSource = "demo_sandbox"
        ),
        SocialPost(
            id = "demo_ig_post_1",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalPostId = "1804920192841",
            permalink = "https://www.instagram.com/",
            caption = "Minimalist creator desk tour — acoustic panels, key light & wired audio chain #setuptour",
            mediaType = MediaKind.REEL.name,
            thumbnailUrl = HERO_DRAWABLE_URI,
            publishedAtIso = "2026-12-11T14:00:00Z",
            likeCount = 8_740L,
            commentCount = 186L,
            shareCount = 430L,
            viewCount = 104_200L,
            reachCount = 91_450L,
            metricsAvailable = true,
            syncSource = "demo_sandbox"
        ),
        SocialPost(
            id = "demo_ig_post_2",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalPostId = "1804810093122",
            permalink = "https://www.instagram.com/",
            caption = "5 frame composition rules for crisp brand carousels #visualdesign #instagramreels",
            mediaType = MediaKind.CAROUSEL.name,
            thumbnailUrl = STUDIO_DRAWABLE_URI,
            publishedAtIso = "2026-12-07T11:30:00Z",
            likeCount = 6_190L,
            commentCount = 124L,
            shareCount = 315L,
            viewCount = 68_400L,
            reachCount = 62_100L,
            metricsAvailable = true,
            syncSource = "demo_sandbox"
        )
    )

    fun mediaFiles(): List<MediaFileItem> = listOf(
        MediaFileItem(
            id = "demo_media_1",
            userId = DEMO_USER_ID,
            localUri = HERO_DRAWABLE_URI,
            displayName = "neon_studio_backdrop_4k.jpg",
            mimeType = "image/jpeg",
            mediaType = MediaKind.IMAGE.name,
            sizeBytes = 1_840_000L,
            durationMs = 0L,
            width = 1920L,
            height = 1080L,
            tag = "Demo Asset",
            reusedCount = 2L
        ),
        MediaFileItem(
            id = "demo_media_2",
            userId = DEMO_USER_ID,
            localUri = STUDIO_DRAWABLE_URI,
            displayName = "behind_the_scenes_reel_cut.mp4",
            mimeType = "video/mp4",
            mediaType = MediaKind.VIDEO.name,
            sizeBytes = 18_420_000L,
            durationMs = 28_000L,
            width = 1080L,
            height = 1920L,
            tag = "Demo Reel",
            reusedCount = 1L
        )
    )

    fun drafts(): List<PostDraft> = listOf(
        PostDraft(
            id = "demo_draft_1",
            userId = DEMO_USER_ID,
            title = "Weekend Studio Lighting Breakdown",
            captionTikTok = "How we light moody creator portraits in a small bedroom studio.",
            captionInstagram = "Full gear & diffusion breakdown for moody studio portraits. Save this for your next shoot.",
            hashtags = "#creatorstudio #lightingdesign #reels",
            targetPlatforms = listOf(SocialPlatform.TIKTOK.name, SocialPlatform.INSTAGRAM.name),
            mediaUri = STUDIO_DRAWABLE_URI,
            mediaType = MediaKind.VIDEO.name,
            mediaMimeType = "video/mp4",
            mediaDurationMs = 28_000L,
            mediaSizeBytes = 18_420_000L,
            tiktokPrivacy = TikTokPrivacy.PUBLIC_TO_EVERYONE.name,
            allowComments = true,
            allowDuet = true,
            allowStitch = true,
            shareToFeed = true,
            publishAsReel = true,
            status = DraftStatus.DRAFT.name
        ),
        PostDraft(
            id = "demo_draft_2",
            userId = DEMO_USER_ID,
            title = "Obsidian LUT Carousel Preview",
            captionTikTok = "",
            captionInstagram = "Before vs. after frame calibration using our low-key contrast profile.",
            hashtags = "#colorgrade #photography #noir",
            targetPlatforms = listOf(SocialPlatform.INSTAGRAM.name),
            mediaUri = HERO_DRAWABLE_URI,
            mediaType = MediaKind.IMAGE.name,
            mediaMimeType = "image/jpeg",
            mediaDurationMs = 0L,
            mediaSizeBytes = 1_840_000L,
            tiktokPrivacy = TikTokPrivacy.SELF_ONLY.name,
            allowComments = true,
            allowDuet = false,
            allowStitch = false,
            shareToFeed = true,
            publishAsReel = false,
            status = DraftStatus.SCHEDULED.name,
            scheduledForEpochMs = System.currentTimeMillis() + 14_400_000L
        )
    )

    fun publishingJobs(): List<PublishingJob> = listOf(
        PublishingJob(
            id = "demo_job_1",
            userId = DEMO_USER_ID,
            draftId = "demo_draft_1",
            idempotencyKey = "demo_pub_001",
            targetPlatforms = listOf(SocialPlatform.TIKTOK.name, SocialPlatform.INSTAGRAM.name),
            overallStatus = "COMPLETED"
        )
    )

    fun publishingResults(): List<PublishingResult> = listOf(
        PublishingResult(
            id = "demo_res_tt_1",
            userId = DEMO_USER_ID,
            jobId = "demo_job_1",
            draftId = "demo_draft_1",
            platform = SocialPlatform.TIKTOK.name,
            status = ResultStatus.PUBLISHED.name,
            progressPercent = 100L,
            externalPostId = "7391048291001",
            permalink = "https://www.tiktok.com/"
        ),
        PublishingResult(
            id = "demo_res_ig_1",
            userId = DEMO_USER_ID,
            jobId = "demo_job_1",
            draftId = "demo_draft_1",
            platform = SocialPlatform.INSTAGRAM.name,
            status = ResultStatus.PUBLISHED.name,
            progressPercent = 100L,
            externalPostId = "1804920192841",
            permalink = "https://www.instagram.com/"
        )
    )

    fun comments(): List<SocialComment> = listOf(
        SocialComment(
            id = "demo_cmt_1",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalCommentId = "ig_cmt_901",
            postExternalId = "1804920192841",
            authorHandle = "alex.creates",
            text = "What softbox size did you mount on the overhead boom?",
            timestampIso = "2h ago",
            canReply = true,
            replied = false
        ),
        SocialComment(
            id = "demo_cmt_2",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalCommentId = "ig_cmt_902",
            postExternalId = "1804920192841",
            authorHandle = "studio.kaito",
            text = "That rim light separation on the matte backdrop is clean.",
            timestampIso = "5h ago",
            canReply = true,
            replied = true,
            replyText = "Appreciate it! Using a 20-degree grid on the rim light."
        ),
        SocialComment(
            id = "demo_cmt_3",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalCommentId = "ig_cmt_903",
            postExternalId = "1804810093122",
            authorHandle = "mira.frames",
            text = "Would love a follow-up post on exporting vertical 4K without compression.",
            timestampIso = "1d ago",
            canReply = true,
            replied = false
        )
    )

    fun conversations(): List<InboxConversation> = listOf(
        InboxConversation(
            id = "demo_conv_1",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalThreadId = "ig_thread_101",
            participantHandle = "luna.agency",
            participantName = "Luna Brand Partnerships",
            lastMessagePreview = "Hi Noir Studio! Are you open to a Q1 camera gear Reel collab?",
            unreadCount = 1L,
            status = "ACTIVE",
            lastMessageAtIso = "18m ago"
        ),
        InboxConversation(
            id = "demo_conv_2",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalThreadId = "ig_thread_102",
            participantHandle = "marcus.audio",
            participantName = "Marcus Vance",
            lastMessagePreview = "Sent over the stems for the studio intro track—let me know what you think.",
            unreadCount = 0L,
            status = "ACTIVE",
            lastMessageAtIso = "3h ago"
        ),
        InboxConversation(
            id = "demo_conv_3",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            externalThreadId = "ig_thread_103",
            participantHandle = "elena.design",
            participantName = "Elena R.",
            lastMessagePreview = "Thanks for sharing the color LUT breakdown!",
            unreadCount = 0L,
            status = "ACTIVE",
            lastMessageAtIso = "Yesterday"
        )
    )

    fun notifications(): List<AppNotification> = listOf(
        AppNotification(
            id = "demo_notif_1",
            userId = DEMO_USER_ID,
            platform = "SYSTEM",
            category = NotificationCategory.SYSTEM.name,
            title = "Full App Demo Mode Active",
            body = "You are exploring Noir Social without an account login using local sandbox data. Sign in with Google anytime for Cloud Firestore & live OAuth.",
            read = false
        ),
        AppNotification(
            id = "demo_notif_2",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.INSTAGRAM.name,
            category = NotificationCategory.ENGAGEMENT.name,
            title = "New Collab Message from @luna.agency",
            body = "Open Unified Inbox to test sending a simulated reply in Demo Mode.",
            read = false,
            actionRoute = "inbox"
        ),
        AppNotification(
            id = "demo_notif_3",
            userId = DEMO_USER_ID,
            platform = SocialPlatform.TIKTOK.name,
            category = NotificationCategory.PUBLISHING.name,
            title = "TikTok Demo Video Published",
            body = "3-point neon rim lighting setup reached 214.5K demo views.",
            read = true,
            actionRoute = "analytics"
        )
    )

    fun analyticsSnapshots(): List<AnalyticsSnapshot> = listOf(
        // DAILY
        AnalyticsSnapshot("d_comb_1", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.DAILY.name, "Mon", 238_400, 31_200, 44_900, 41_800, 3_420, 94, 2, true),
        AnalyticsSnapshot("d_comb_2", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.DAILY.name, "Tue", 238_950, 38_500, 52_100, 49_200, 4_110, 118, 1, true),
        AnalyticsSnapshot("d_comb_3", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.DAILY.name, "Wed", 239_410, 42_100, 58_400, 54_000, 4_680, 142, 2, true),
        AnalyticsSnapshot("d_comb_4", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.DAILY.name, "Thu", 240_120, 56_800, 74_300, 69_400, 6_190, 189, 2, true),
        AnalyticsSnapshot("d_comb_5", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.DAILY.name, "Fri", 240_800, 64_400, 86_200, 81_700, 7_340, 224, 3, true),
        AnalyticsSnapshot("d_tt_1", DEMO_USER_ID, SocialPlatform.TIKTOK.name, AnalyticsPeriod.DAILY.name, "Thu", 147_600, 36_400, 42_000, 45_900, 4_120, 115, 1, true),
        AnalyticsSnapshot("d_tt_2", DEMO_USER_ID, SocialPlatform.TIKTOK.name, AnalyticsPeriod.DAILY.name, "Fri", 148_200, 41_200, 49_800, 54_300, 4_890, 141, 2, true),
        AnalyticsSnapshot("d_ig_1", DEMO_USER_ID, SocialPlatform.INSTAGRAM.name, AnalyticsPeriod.DAILY.name, "Thu", 92_520, 20_400, 32_300, 23_500, 2_070, 74, 1, true),
        AnalyticsSnapshot("d_ig_2", DEMO_USER_ID, SocialPlatform.INSTAGRAM.name, AnalyticsPeriod.DAILY.name, "Fri", 92_600, 23_200, 36_400, 27_400, 2_450, 83, 1, true),
        // WEEKLY
        AnalyticsSnapshot("w_comb_1", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.WEEKLY.name, "Wk 1", 229_000, 182_000, 241_000, 219_000, 18_400, 540, 7, true),
        AnalyticsSnapshot("w_comb_2", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.WEEKLY.name, "Wk 2", 234_500, 209_000, 278_000, 254_000, 21_900, 628, 8, true),
        AnalyticsSnapshot("w_comb_3", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.WEEKLY.name, "Wk 3", 240_800, 233_000, 315_900, 296_100, 25_740, 767, 10, true),
        // MONTHLY
        AnalyticsSnapshot("m_comb_1", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.MONTHLY.name, "Oct", 214_000, 740_000, 980_000, 890_000, 74_200, 2_140, 28, true),
        AnalyticsSnapshot("m_comb_2", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.MONTHLY.name, "Nov", 228_400, 865_000, 1_140_000, 1_045_000, 88_900, 2_590, 31, true),
        AnalyticsSnapshot("m_comb_3", DEMO_USER_ID, "COMBINED", AnalyticsPeriod.MONTHLY.name, "Dec", 240_800, 948_000, 1_290_000, 1_195_000, 102_400, 2_980, 34, true)
    )

    fun scheduledPosts(): List<ScheduledPost> = listOf(
        ScheduledPost(
            id = "demo_sched_1",
            userId = DEMO_USER_ID,
            draftId = "demo_draft_2",
            platform = SocialPlatform.INSTAGRAM.name,
            caption = "Before vs. after frame calibration using our low-key contrast profile. #colorgrade #photography",
            mediaUri = HERO_DRAWABLE_URI,
            mediaType = MediaKind.IMAGE.name,
            scheduledForEpochMs = System.currentTimeMillis() + 14_400_000L,
            executionMode = ExecutionMode.BACKEND_TRIGGER.name,
            status = ScheduledStatus.SCHEDULED.name,
            statusNote = "Demo Sandbox queue item — tap Cancel or schedule more from Studio."
        ),
        ScheduledPost(
            id = "demo_sched_2",
            userId = DEMO_USER_ID,
            draftId = "demo_draft_1",
            platform = SocialPlatform.TIKTOK.name,
            caption = "Weekend Studio Lighting Breakdown — 3 light modifiers in 30 seconds #creatorstudio",
            mediaUri = STUDIO_DRAWABLE_URI,
            mediaType = MediaKind.VIDEO.name,
            scheduledForEpochMs = System.currentTimeMillis() + 43_200_000L,
            executionMode = ExecutionMode.BACKEND_TRIGGER.name,
            status = ScheduledStatus.SCHEDULED.name,
            statusNote = "Demo Sandbox queue item — ready for scheduled trigger."
        )
    )
}
