package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.demo.DemoDataFixtures
import com.example.data.oauth.OAuthCallbackResult
import com.example.data.oauth.OAuthManager
import com.example.domain.model.DeveloperApiConfig
import com.example.domain.model.SocialPlatform
import com.example.domain.model.ThemePreference
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.NoirAppShell
import com.example.ui.theme.NoirGlassCard
import com.example.ui.theme.NoirSocialTheme
import com.example.ui.theme.PlatformBadge
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appResources_matchNoirSocialConfiguration() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Noir Social", context.getString(R.string.app_name))
        assertEquals(
            "ai-studio-android-noirsoci-cd38916f-56d8-4b50-a881-b36bce9f46b0",
            context.getString(R.string.firestore_database_id)
        )
        assertTrue(context.getString(R.string.default_web_client_id).isNotBlank())
    }

    @Test
    fun oauthManager_buildsTikTokAuthorizationWithPkceS256() {
        val config = DeveloperApiConfig(
            tiktokClientKey = "aw_test_client_key_123",
            instagramAppId = "",
            backendBaseUrl = "https://noir-api.example.run.app"
        )
        val result = OAuthManager.buildTikTokAuthorization(config)
        assertTrue(result.isSuccess)
        val launch = result.getOrThrow()
        assertEquals("https", launch.authorizationUri.scheme)
        assertEquals("www.tiktok.com", launch.authorizationUri.host)
        assertEquals("aw_test_client_key_123", launch.authorizationUri.getQueryParameter("client_key"))
        assertEquals("S256", launch.authorizationUri.getQueryParameter("code_challenge_method"))
        assertEquals(
            "https://noir-api.example.run.app/oauth/tiktok/callback",
            launch.authorizationUri.getQueryParameter("redirect_uri")
        )
        assertEquals(
            launch.authorizationUri.getQueryParameter("code_challenge"),
            OAuthManager.computeS256Challenge(launch.pendingSession.codeVerifier)
        )
        assertNotEquals(
            launch.pendingSession.codeVerifier,
            launch.authorizationUri.getQueryParameter("code_challenge")
        )
    }

    @Test
    fun oauthManager_failsWhenClientKeyMissing() {
        val result = OAuthManager.buildTikTokAuthorization(DeveloperApiConfig())
        assertTrue(result.isFailure)

        val igResult = OAuthManager.buildInstagramAuthorization(DeveloperApiConfig())
        assertTrue(igResult.isFailure)
    }

    @Test
    fun oauthManager_parsesCallbacksAccurately() {
        val successUri = Uri.parse("noirsocial://oauth/instagram/callback?code=ig_code_99&state=st_abc")
        val parsedSuccess = OAuthManager.parseCallbackUri(successUri)
        assertTrue(parsedSuccess is OAuthCallbackResult.Success)
        val success = parsedSuccess as OAuthCallbackResult.Success
        assertEquals(SocialPlatform.INSTAGRAM, success.platform)
        assertEquals("ig_code_99", success.code)
        assertEquals("st_abc", success.state)

        val errorUri = Uri.parse("noirsocial://oauth/tiktok/callback?error=access_denied&error_description=User+cancelled")
        val parsedError = OAuthManager.parseCallbackUri(errorUri)
        assertTrue(parsedError is OAuthCallbackResult.Failure)
        val failure = parsedError as OAuthCallbackResult.Failure
        assertEquals(SocialPlatform.TIKTOK, failure.platform)
        assertEquals("access_denied", failure.error)

        val unrelatedUri = Uri.parse("https://example.com/other")
        assertNull(OAuthManager.parseCallbackUri(unrelatedUri))
    }

    @Test
    fun noirThemeAndAuthScreen_renderGoogleSignInGate() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        assertNotNull(FirebaseApp.getInstance())

        composeRule.setContent {
            NoirSocialTheme(themePreference = ThemePreference.DARK) {
                AuthScreen(onAuthSuccess = {})
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("NOIR SOCIAL").assertIsDisplayed()
        composeRule.onNodeWithTag("google_signin_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("enter_demo_mode_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun authScreen_tappingDemoModeInvokesCallbackWithoutLogin() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        var enteredDemo = false
        composeRule.setContent {
            NoirSocialTheme(themePreference = ThemePreference.DARK) {
                AuthScreen(
                    onAuthSuccess = {},
                    onEnterDemoMode = { enteredDemo = true }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enter_demo_mode_button").performScrollTo().performClick()
        assertTrue(enteredDemo)
    }

    @Test
    fun noirAppShell_demoModeOpensFullStudioAndNavigatesTabsWithoutLogin() {
        var exitedDemo = false
        composeRule.setContent {
            NoirAppShell(
                currentUserId = DemoDataFixtures.DEMO_USER_ID,
                isDemoMode = true,
                userEmail = DemoDataFixtures.DEMO_EMAIL,
                userDisplayName = DemoDataFixtures.DEMO_DISPLAY_NAME,
                incomingOAuthUri = null,
                onOAuthUriConsumed = {},
                onSignOut = { exitedDemo = true }
            )
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("demo_mode_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Studio Command").assertIsDisplayed()
        composeRule.onNodeWithTag("home_feed_list").performScrollToNode(hasText("Unread DMs"))
        composeRule.onNodeWithText("Unread DMs").assertIsDisplayed()
        composeRule.onNodeWithText("Open Comments").assertIsDisplayed()
        composeRule.onNodeWithTag("home_feed_list").performScrollToNode(hasText("148.2K", substring = true))
        composeRule.onNodeWithText("148.2K", substring = true).assertIsDisplayed()

        composeRule.onNodeWithTag("nav_publish").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Publishing Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_form_list").performScrollToNode(hasText("Quick Attach from Library"))
        composeRule.onNodeWithText("Quick Attach from Library").assertIsDisplayed()
        composeRule.onNodeWithTag("studio_form_list").performScrollToNode(hasText("Tomorrow"))
        composeRule.onNodeWithText("Tomorrow").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_inbox").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Unified Inbox").assertIsDisplayed()
        composeRule.onNodeWithText("Active Conversations").assertIsDisplayed()
        composeRule.onNodeWithText("Luna Brand Partnerships").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_analytics").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Analytics & Insights").assertIsDisplayed()
        composeRule.onNodeWithText("Combined").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_list").performScrollToNode(hasText("240.8K"))
        composeRule.onAllNodesWithText("240.8K").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_list").performScrollToNode(hasText("Mon"))
        composeRule.onNodeWithText("Mon").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Noir Demo Studio").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_api_setup_button").assertIsDisplayed()

        composeRule.onNodeWithTag("exit_demo_mode_button").performClick()
        assertTrue(exitedDemo)
    }

    @Test
    fun noirGlassCardAndPlatformBadge_renderInLightAndDarkThemes() {
        composeRule.setContent {
            NoirSocialTheme(themePreference = ThemePreference.LIGHT) {
                NoirGlassCard {
                    PlatformBadge(platform = SocialPlatform.TIKTOK)
                    Text("Studio Ready")
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("TikTok").assertIsDisplayed()
        composeRule.onNodeWithText("Studio Ready").assertIsDisplayed()
        assertFalse(DeveloperApiConfig().hasValidBackendUrl)
    }
}
