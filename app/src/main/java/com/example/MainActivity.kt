package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.demo.DemoDataFixtures
import com.example.data.local.AppPreferencesDataStore
import com.example.data.local.LocalAppPreferences
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutUser
import com.example.ui.screens.NoirAppShell
import com.example.ui.theme.NoirSocialTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pendingOAuthUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingOAuthUri = intent?.data

        setContent {
            NoirSocialAppRoot(
                incomingOAuthUri = pendingOAuthUri,
                onOAuthUriConsumed = { pendingOAuthUri = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.data?.let { uri ->
            pendingOAuthUri = uri
        }
    }
}

@Composable
fun NoirSocialAppRoot(
    incomingOAuthUri: Uri?,
    onOAuthUriConsumed: () -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefsStore = remember(context) { AppPreferencesDataStore(context) }
    val localPrefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = LocalAppPreferences())

    val user = currentUser
    LaunchedEffect(user?.uid) {
        if (user != null && localPrefs.demoModeEnabled) {
            prefsStore.setDemoModeEnabled(false)
        }
    }

    if (user != null) {
        key(user.uid) {
            NoirAppShell(
                currentUserId = user.uid,
                isDemoMode = false,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName ?: "Noir Creator",
                incomingOAuthUri = incomingOAuthUri,
                onOAuthUriConsumed = onOAuthUriConsumed,
                onSignOut = {
                    signOutUser(credentialManager, scope)
                }
            )
        }
    } else if (localPrefs.demoModeEnabled) {
        key(DemoDataFixtures.DEMO_USER_ID) {
            NoirAppShell(
                currentUserId = DemoDataFixtures.DEMO_USER_ID,
                isDemoMode = true,
                userEmail = DemoDataFixtures.DEMO_EMAIL,
                userDisplayName = DemoDataFixtures.DEMO_DISPLAY_NAME,
                incomingOAuthUri = incomingOAuthUri,
                onOAuthUriConsumed = onOAuthUriConsumed,
                onSignOut = {
                    scope.launch { prefsStore.setDemoModeEnabled(false) }
                }
            )
        }
    } else {
        NoirSocialTheme(themePreference = localPrefs.themePreference) {
            AuthScreen(
                onAuthSuccess = {
                    scope.launch { prefsStore.setDemoModeEnabled(false) }
                },
                onEnterDemoMode = {
                    scope.launch { prefsStore.setDemoModeEnabled(true) }
                }
            )
        }
    }
}
