package com.example.data.oauth

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.example.data.local.PendingOAuthSession
import com.example.domain.model.DeveloperApiConfig
import com.example.domain.model.SocialPlatform
import java.security.MessageDigest
import java.security.SecureRandom

data class OAuthLaunchRequest(
    val authorizationUri: Uri,
    val pendingSession: PendingOAuthSession
)

sealed interface OAuthCallbackResult {
    data class Success(
        val platform: SocialPlatform,
        val code: String,
        val state: String
    ) : OAuthCallbackResult

    data class Failure(
        val platform: SocialPlatform?,
        val error: String,
        val description: String
    ) : OAuthCallbackResult
}

object OAuthManager {
    const val CALLBACK_SCHEME = "noirsocial"
    const val CALLBACK_HOST = "oauth"
    const val TIKTOK_CALLBACK_APP_URI = "noirsocial://oauth/tiktok/callback"
    const val INSTAGRAM_CALLBACK_APP_URI = "noirsocial://oauth/instagram/callback"

    private val secureRandom = SecureRandom()

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(48)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateStateNonce(): String {
        val bytes = ByteArray(24)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun computeS256Challenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun buildTikTokAuthorization(
        config: DeveloperApiConfig,
        scopes: List<String> = listOf("user.info.basic", "user.info.stats", "video.list", "video.upload", "video.publish")
    ): Result<OAuthLaunchRequest> {
        if (!config.hasTikTokClientKey) {
            return Result.failure(IllegalStateException("TikTok Client Key is not configured. Complete Guided API Setup first."))
        }
        val state = generateStateNonce()
        val verifier = generateCodeVerifier()
        val challenge = computeS256Challenge(verifier)
        val redirectUri = if (config.hasValidBackendUrl) {
            "${config.backendBaseUrl}/oauth/tiktok/callback"
        } else {
            TIKTOK_CALLBACK_APP_URI
        }

        val uri = Uri.parse("https://www.tiktok.com/v2/auth/authorize/")
            .buildUpon()
            .appendQueryParameter("client_key", config.tiktokClientKey)
            .appendQueryParameter("scope", scopes.joinToString(","))
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .build()

        return Result.success(
            OAuthLaunchRequest(
                authorizationUri = uri,
                pendingSession = PendingOAuthSession(
                    platform = SocialPlatform.TIKTOK,
                    state = state,
                    codeVerifier = verifier,
                    redirectUri = redirectUri,
                    startedAtEpochMs = System.currentTimeMillis()
                )
            )
        )
    }

    fun buildInstagramAuthorization(
        config: DeveloperApiConfig,
        scopes: List<String> = listOf(
            "instagram_business_basic",
            "instagram_business_content_publish",
            "instagram_business_manage_comments",
            "instagram_business_manage_messages",
            "instagram_business_manage_insights"
        )
    ): Result<OAuthLaunchRequest> {
        if (!config.hasInstagramAppId) {
            return Result.failure(IllegalStateException("Instagram App ID is not configured. Complete Guided API Setup first."))
        }
        val state = generateStateNonce()
        val verifier = generateCodeVerifier()
        val redirectUri = if (config.hasValidBackendUrl) {
            "${config.backendBaseUrl}/oauth/instagram/callback"
        } else {
            INSTAGRAM_CALLBACK_APP_URI
        }

        val uri = Uri.parse("https://www.instagram.com/oauth/authorize")
            .buildUpon()
            .appendQueryParameter("enable_fb_login", "0")
            .appendQueryParameter("force_authentication", "1")
            .appendQueryParameter("client_id", config.instagramAppId)
            .appendQueryParameter("redirect_uri", redirectUri)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("scope", scopes.joinToString(","))
            .appendQueryParameter("state", state)
            .build()

        return Result.success(
            OAuthLaunchRequest(
                authorizationUri = uri,
                pendingSession = PendingOAuthSession(
                    platform = SocialPlatform.INSTAGRAM,
                    state = state,
                    codeVerifier = verifier,
                    redirectUri = redirectUri,
                    startedAtEpochMs = System.currentTimeMillis()
                )
            )
        )
    }

    fun parseCallbackUri(uri: Uri?): OAuthCallbackResult? {
        if (uri == null) return null
        if (uri.scheme != CALLBACK_SCHEME || uri.host != CALLBACK_HOST) return null
        val path = uri.path.orEmpty()
        val platform = when {
            path.contains("tiktok", ignoreCase = true) -> SocialPlatform.TIKTOK
            path.contains("instagram", ignoreCase = true) -> SocialPlatform.INSTAGRAM
            else -> null
        }

        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            val desc = uri.getQueryParameter("error_description") ?: "Authorization was cancelled or denied."
            return OAuthCallbackResult.Failure(platform, error, desc)
        }

        val code = uri.getQueryParameter("code")
        val state = uri.getQueryParameter("state")
        if (platform == null || code.isNullOrBlank() || state.isNullOrBlank()) {
            return OAuthCallbackResult.Failure(
                platform = platform,
                error = "invalid_callback",
                description = "OAuth callback did not include a valid authorization code and state."
            )
        }
        return OAuthCallbackResult.Success(platform = platform, code = code, state = state)
    }

    fun launchBrowserUri(context: Context, uri: Uri): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openOfficialPlatformApp(
        context: Context,
        platform: SocialPlatform,
        permalinkOrUrl: String? = null
    ): Boolean {
        val targetUri = when {
            !permalinkOrUrl.isNullOrBlank() && permalinkOrUrl.startsWith("https://") -> Uri.parse(permalinkOrUrl)
            platform == SocialPlatform.TIKTOK -> Uri.parse("https://www.tiktok.com/")
            else -> Uri.parse("https://www.instagram.com/")
        }
        val intent = Intent(Intent.ACTION_VIEW, targetUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
