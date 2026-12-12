package com.example.domain.model

data class DeveloperApiConfig(
    val tiktokClientKey: String = "",
    val instagramAppId: String = "",
    val backendBaseUrl: String = ""
) {
    val hasTikTokClientKey: Boolean
        get() = tiktokClientKey.isNotBlank() && !tiktokClientKey.startsWith("YOUR_")

    val hasInstagramAppId: Boolean
        get() = instagramAppId.isNotBlank() && !instagramAppId.startsWith("YOUR_")

    val hasValidBackendUrl: Boolean
        get() = backendBaseUrl.startsWith("https://") && backendBaseUrl.length > 10
}

enum class CheckState {
    CONFIGURED,
    MISSING,
    ACTION_REQUIRED
}

data class ConfigCheckItem(
    val id: String,
    val platform: String,
    val title: String,
    val detail: String,
    val state: CheckState,
    val actionHint: String
)

data class PlatformCapabilitySummary(
    val tiktokProfileRead: Boolean,
    val tiktokVideoList: Boolean,
    val tiktokVideoPublish: Boolean,
    val tiktokVideoManage: Boolean,
    val tiktokMessagingSupportedByOfficialApi: Boolean = false,
    val instagramProfileRead: Boolean,
    val instagramContentPublish: Boolean,
    val instagramCommentManage: Boolean,
    val instagramMessaging: Boolean,
    val instagramInsights: Boolean
)

data class ReviewGuideTemplate(
    val platform: SocialPlatform,
    val portalUrl: String,
    val appSummaryCopy: String,
    val callbackUrls: List<String>,
    val scopeJustifications: List<Pair<String, String>>,
    val setupSteps: List<String>
)

data class ReadinessReport(
    val config: DeveloperApiConfig,
    val checkItems: List<ConfigCheckItem>,
    val tiktokOAuthReady: Boolean,
    val instagramOAuthReady: Boolean,
    val backendReachable: Boolean?,
    val backendStatusMessage: String,
    val capabilities: PlatformCapabilitySummary,
    val tiktokCallbackAppUri: String,
    val instagramCallbackAppUri: String,
    val tiktokCallbackHttpsUri: String,
    val instagramCallbackHttpsUri: String,
    val reviewGuides: List<ReviewGuideTemplate>
)
