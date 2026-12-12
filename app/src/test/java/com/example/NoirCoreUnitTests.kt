package com.example

import com.example.data.network.NetworkClientFactory
import com.example.data.oauth.ApiReadinessEngine
import com.example.domain.model.CheckState
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.ConnectionStatus
import com.example.domain.model.DeveloperApiConfig
import com.example.domain.model.MediaKind
import com.example.domain.model.PermissionStatus
import com.example.domain.model.SocialPlatform
import com.example.domain.model.TikTokPrivacy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoirCoreUnitTests {

    @Test
    fun apiReadinessEngine_flagsMissingConfigAndEnforcesTikTokDmUnsupported() {
        val perms = ApiReadinessEngine.defaultPermissions("user_1")
        val report = ApiReadinessEngine.evaluateReadiness(
            config = DeveloperApiConfig(),
            accounts = emptyList(),
            permissions = perms,
            backendReachable = null,
            backendStatusMessage = "Not checked"
        )

        assertFalse(report.tiktokOAuthReady)
        assertFalse(report.instagramOAuthReady)
        assertFalse(report.capabilities.tiktokMessagingSupportedByOfficialApi)
        assertFalse(report.capabilities.instagramMessaging)
        assertEquals(CheckState.MISSING, report.checkItems.first { it.id == "chk_tiktok_key" }.state)
        assertEquals(CheckState.MISSING, report.checkItems.first { it.id == "chk_ig_app_id" }.state)
        assertEquals(CheckState.MISSING, report.checkItems.first { it.id == "chk_backend_url" }.state)
    }

    @Test
    fun apiReadinessEngine_activatesCapabilitiesOnlyWhenScopesGranted() {
        val perms = ApiReadinessEngine.defaultPermissions("user_1").map { perm ->
            when (perm.scopeName) {
                "user.info.basic",
                "video.publish",
                "instagram_business_basic",
                "instagram_business_manage_messages" -> perm.copy(status = PermissionStatus.GRANTED.name)
                else -> perm
            }
        }
        val accounts = listOf(
            ConnectedAccount(
                id = "tiktok_primary",
                userId = "user_1",
                platform = SocialPlatform.TIKTOK.name,
                connectionStatus = ConnectionStatus.CONNECTED.name
            ),
            ConnectedAccount(
                id = "instagram_primary",
                userId = "user_1",
                platform = SocialPlatform.INSTAGRAM.name,
                connectionStatus = ConnectionStatus.CONNECTED.name
            )
        )
        val report = ApiReadinessEngine.evaluateReadiness(
            config = DeveloperApiConfig(
                tiktokClientKey = "tt_key_abc",
                instagramAppId = "ig_app_999",
                backendBaseUrl = "https://noir.example.com"
            ),
            accounts = accounts,
            permissions = perms,
            backendReachable = true,
            backendStatusMessage = "Healthy"
        )

        assertTrue(report.tiktokOAuthReady)
        assertTrue(report.instagramOAuthReady)
        assertTrue(report.capabilities.tiktokProfileRead)
        assertTrue(report.capabilities.tiktokVideoPublish)
        assertFalse(report.capabilities.tiktokVideoList)
        assertFalse(report.capabilities.tiktokMessagingSupportedByOfficialApi)
        assertTrue(report.capabilities.instagramProfileRead)
        assertTrue(report.capabilities.instagramMessaging)
        assertFalse(report.capabilities.instagramContentPublish)
        assertEquals(
            "https://noir.example.com/oauth/tiktok/callback",
            report.tiktokCallbackHttpsUri
        )
    }

    @Test
    fun mediaValidator_enforcesPlatformLimitsAndMediaPresence() {
        val noMedia = com.example.data.repository.MediaValidator.validateForPlatforms(
            platforms = setOf(SocialPlatform.TIKTOK),
            captionTikTok = "Hello",
            captionInstagram = "",
            hashtags = "#creator",
            mediaType = MediaKind.NONE,
            mimeType = null,
            sizeBytes = 0L,
            durationMs = 0L
        )
        assertFalse(noMedia.valid)

        val oversizedIgImage = com.example.data.repository.MediaValidator.validateForPlatforms(
            platforms = setOf(SocialPlatform.INSTAGRAM),
            captionTikTok = "",
            captionInstagram = "Studio shot",
            hashtags = "#photography",
            mediaType = MediaKind.IMAGE,
            mimeType = "image/jpeg",
            sizeBytes = 12L * 1024L * 1024L,
            durationMs = 0L
        )
        assertFalse(oversizedIgImage.valid)
        assertTrue(oversizedIgImage.errors.any { it.contains("8 MB") })

        val validCrossPost = com.example.data.repository.MediaValidator.validateForPlatforms(
            platforms = setOf(SocialPlatform.TIKTOK, SocialPlatform.INSTAGRAM),
            captionTikTok = "Behind the scenes",
            captionInstagram = "Behind the scenes in the studio",
            hashtags = "#bts #reels",
            mediaType = MediaKind.VIDEO,
            mimeType = "video/mp4",
            sizeBytes = 25L * 1024L * 1024L,
            durationMs = 30_000L
        )
        assertTrue(validCrossPost.valid)
        assertTrue(validCrossPost.errors.isEmpty())
    }

    @Test
    fun demoDataFixtures_provideCompleteSandboxAcrossAllModules() {
        val accounts = com.example.data.demo.DemoDataFixtures.connectedAccounts()
        val permissions = com.example.data.demo.DemoDataFixtures.permissions()
        assertEquals(2, accounts.size)
        assertTrue(com.example.data.demo.DemoDataFixtures.posts().isNotEmpty())
        assertTrue(com.example.data.demo.DemoDataFixtures.drafts().isNotEmpty())
        assertTrue(com.example.data.demo.DemoDataFixtures.comments().isNotEmpty())
        assertTrue(com.example.data.demo.DemoDataFixtures.conversations().isNotEmpty())
        assertTrue(com.example.data.demo.DemoDataFixtures.analyticsSnapshots().isNotEmpty())
        assertTrue(com.example.data.demo.DemoDataFixtures.scheduledPosts().isNotEmpty())
        assertTrue(com.example.data.demo.DemoDataFixtures.mediaFiles().isNotEmpty())

        val readiness = ApiReadinessEngine.evaluateReadiness(
            config = DeveloperApiConfig(),
            accounts = accounts,
            permissions = permissions,
            backendReachable = true,
            backendStatusMessage = "Demo Sandbox"
        )
        assertTrue(readiness.capabilities.instagramMessaging)
        assertTrue(readiness.capabilities.tiktokVideoPublish)
        assertFalse(readiness.capabilities.tiktokMessagingSupportedByOfficialApi)
    }

    @Test
    fun networkClientFactory_enforcesHttpsOnlyBackendUrls() {
        assertFalse(NetworkClientFactory.isValidHttpsBaseUrl("http://insecure.example.com"))
        assertFalse(NetworkClientFactory.isValidHttpsBaseUrl(""))
        assertNull(NetworkClientFactory.createBackendApi("http://insecure.example.com"))
        assertTrue(NetworkClientFactory.isValidHttpsBaseUrl("https://api.noirsocial.app"))
        assertEquals("SELF_ONLY", TikTokPrivacy.SELF_ONLY.apiValue)
    }

    @Test
    fun noirFormattingHelpers_formatCompactCountsAndFileSizes() {
        assertEquals("0", com.example.ui.theme.formatCompactNumber(0L))
        assertEquals("965", com.example.ui.theme.formatCompactNumber(965L))
        assertEquals("1K", com.example.ui.theme.formatCompactNumber(1_000L))
        assertEquals("148.2K", com.example.ui.theme.formatCompactNumber(148_200L))
        assertEquals("1.5M", com.example.ui.theme.formatCompactNumber(1_500_000L))

        assertEquals("512 B", com.example.ui.theme.formatFileSize(512L))
        assertEquals("2 KB", com.example.ui.theme.formatFileSize(2_048L))
        assertEquals("1.8 MB", com.example.ui.theme.formatFileSize(1_887_437L))
    }
}
