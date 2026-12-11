package com.rafaqat.tok.ui.profile

import android.app.Activity
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.AuthCredential
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.rafaqat.tok.R
import com.rafaqat.tok.safety.AppSafety
import com.rafaqat.tok.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private suspend fun tryGoogleIdOption(
    credentialManager: CredentialManager,
    activityContext: Context,
    webClientId: String
): AuthCredential? {
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(false)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    val result = credentialManager.getCredential(activityContext, request)
    val credential = result.credential
    return if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
        GoogleAuthProvider.getCredential(token, null)
    } else {
        null
    }
}

private suspend fun tryBrowserOAuthFallback(activity: Activity): Result<Unit> {
    return try {
        val auth = AppSafety.safeAuth(activity)
            ?: return Result.failure(IllegalStateException("Firebase Auth is unavailable."))
        val pendingTask = auth.pendingAuthResult
        if (pendingTask != null) {
            pendingTask.await()
            return Result.success(Unit)
        }
        val provider = OAuthProvider.newBuilder("google.com")
            .addCustomParameter("prompt", "select_account")
            .build()
        auth.startActivityForSignInWithProvider(activity, provider).await()
        Result.success(Unit)
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        Result.failure(t)
    }
}

fun launchBrowserGoogleSignIn(
    context: Context,
    scope: CoroutineScope,
    onLoadingChanged: (Boolean) -> Unit = {},
    onAuthSessionReady: () -> Unit = {},
    onError: (String) -> Unit
) {
    val activity = AppSafety.findActivity(context)?.takeIf { AppSafety.isActivityAlive(it) }
    if (activity == null) {
        onError("Please reopen Vibza and try Google Sign-In again.")
        return
    }
    onLoadingChanged(true)
    scope.launch {
        try {
            val result = tryBrowserOAuthFallback(activity)
            onLoadingChanged(false)
            result.onSuccess {
                onAuthSessionReady()
            }.onFailure { err ->
                onError(err.localizedMessage ?: "Browser Google Sign-In was cancelled.")
            }
        } catch (c: CancellationException) {
            onLoadingChanged(false)
            throw c
        } catch (t: Throwable) {
            onLoadingChanged(false)
            onError(t.localizedMessage ?: "Google Sign-In failed.")
        }
    }
}

fun launchRealGoogleSignIn(
    context: Context,
    scope: CoroutineScope,
    clearPreviousStateFirst: Boolean = false,
    onLoadingChanged: (Boolean) -> Unit = {},
    onCredentialReady: (AuthCredential) -> Unit,
    onAuthSessionReady: () -> Unit = {},
    onError: (String) -> Unit
) {
    val webClientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        ""
    }
    if (webClientId.isBlank()) {
        onError("Google Sign-In configuration missing (default_web_client_id).")
        return
    }

    onLoadingChanged(true)
    scope.launch {
        val startedAt = System.currentTimeMillis()
        val hostActivity = AppSafety.findActivity(context)?.takeIf { AppSafety.isActivityAlive(it) }
        val activityContext = hostActivity ?: context
        val credentialManager = CredentialManager.create(activityContext)

        var shouldTrySecondaryOrBrowser = false
        var primaryFailureMessage = "Sign-in cancelled. Please select a Google account to continue."

        try {
            if (clearPreviousStateFirst) {
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
            }

            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()

            val result = credentialManager.getCredential(activityContext, request)
            val credential = result.credential

            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                onLoadingChanged(false)
                onCredentialReady(firebaseCredential)
                return@launch
            } else {
                shouldTrySecondaryOrBrowser = true
                primaryFailureMessage = "Unsupported Google credential returned."
            }
        } catch (c: CancellationException) {
            onLoadingChanged(false)
            throw c
        } catch (e: GetCredentialCancellationException) {
            val elapsedMs = System.currentTimeMillis() - startedAt
            Log.w("GoogleAuth", "Google Sign-In cancelled in ${elapsedMs}ms: ${e.message}", e)
            // If Play Services / OEM ROM dismissed the bottom-sheet instantly (< 850ms), auto-recover via fallbacks
            if (elapsedMs < 850L) {
                shouldTrySecondaryOrBrowser = true
            } else {
                onLoadingChanged(false)
                onError("Sign-in cancelled. Tap Continue with Google or use Browser Sign-In below.")
                return@launch
            }
        } catch (e: NoCredentialException) {
            Log.w("GoogleAuth", "NoCredentialException from primary option: ${e.message}", e)
            shouldTrySecondaryOrBrowser = true
            primaryFailureMessage = "No Google credential returned. Trying backup sign-in..."
        } catch (e: GetCredentialException) {
            Log.e("GoogleAuth", "Credential Manager error: ${e.type} - ${e.message}", e)
            shouldTrySecondaryOrBrowser = true
            primaryFailureMessage = e.localizedMessage ?: e.type
        } catch (t: Throwable) {
            Log.e("GoogleAuth", "Unexpected Google Sign-In failure", t)
            shouldTrySecondaryOrBrowser = true
            primaryFailureMessage = t.localizedMessage ?: "Google Sign-In failed"
        }

        if (!shouldTrySecondaryOrBrowser) {
            onLoadingChanged(false)
            onError(primaryFailureMessage)
            return@launch
        }

        // Tier 2: Clear stale Credential Manager state & try GetGoogleIdOption
        try {
            runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
            val fallbackCred = tryGoogleIdOption(credentialManager, activityContext, webClientId)
            if (fallbackCred != null) {
                onLoadingChanged(false)
                onCredentialReady(fallbackCred)
                return@launch
            }
        } catch (c: CancellationException) {
            onLoadingChanged(false)
            throw c
        } catch (t: Throwable) {
            Log.w("GoogleAuth", "Secondary GetGoogleIdOption fallback failed: ${t.message}")
        }

        // Tier 3: Firebase Browser OAuth (works even on OEM ROMs or before SHA-1 propagation)
        if (hostActivity != null) {
            try {
                val browserResult = tryBrowserOAuthFallback(hostActivity)
                onLoadingChanged(false)
                browserResult.onSuccess {
                    onAuthSessionReady()
                }.onFailure { err ->
                    Log.w("GoogleAuth", "Browser OAuth fallback failed", err)
                    onError(err.localizedMessage ?: primaryFailureMessage)
                }
                return@launch
            } catch (c: CancellationException) {
                onLoadingChanged(false)
                throw c
            } catch (t: Throwable) {
                onLoadingChanged(false)
                onError(t.localizedMessage ?: primaryFailureMessage)
                return@launch
            }
        }

        onLoadingChanged(false)
        onError(primaryFailureMessage)
    }
}

@Composable
fun TikTokGoogleLoginScreen(
    onGoogleCredential: (AuthCredential) -> Unit,
    onAuthSessionReady: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var clearOnNextTry by remember { mutableStateOf(false) }
    var lastStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val pendingTask = runCatching { AppSafety.safeAuth(context)?.pendingAuthResult }.getOrNull()
        if (pendingTask != null) {
            isLoading = true
            runCatching { pendingTask.await() }
                .onSuccess {
                    isLoading = false
                    lastStatusMessage = null
                    onAuthSessionReady()
                }
                .onFailure {
                    isLoading = false
                }
        }
    }

    LaunchedEffect(isLoading) {
        if (isLoading) {
            delay(60_000L)
            isLoading = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TikTokBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(24.dp)
            .testTag("tiktok_google_login_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(AuroraEmerald.copy(alpha = 0.55f), AuroraAmberGold.copy(alpha = 0.55f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(TikTokElevatedSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Videocam,
                            contentDescription = "Vibza Studio",
                            tint = AuroraEmerald,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "Welcome to Vibza",
                    fontFamily = OutfitFontFamily,
                    color = TikTokWhite,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Sign in with Google to record original clips, customize your creator space, and connect with your circle.",
                    color = TikTokMutedGray,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                Card(
                    colors = CardDefaults.cardColors(containerColor = TikTokCardGray),
                    border = BorderStroke(1.dp, AuroraBorderSlate),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureRow("Verified Google creator identity")
                        FeatureRow("Zero demo accounts • Start clean from 0")
                        FeatureRow("Real-time cloud sync & Creator Partner ready")
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                lastStatusMessage?.let { status ->
                    Surface(
                        color = AuroraCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AuroraCoral.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = status,
                            color = AuroraIvory,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (!isLoading) {
                            lastStatusMessage = null
                            launchRealGoogleSignIn(
                                context = context,
                                scope = coroutineScope,
                                clearPreviousStateFirst = clearOnNextTry,
                                onLoadingChanged = { isLoading = it },
                                onCredentialReady = { credential ->
                                    clearOnNextTry = false
                                    onGoogleCredential(credential)
                                },
                                onAuthSessionReady = {
                                    clearOnNextTry = false
                                    onAuthSessionReady()
                                },
                                onError = { msg ->
                                    clearOnNextTry = true
                                    lastStatusMessage = msg
                                    AppSafety.safeToast(context, msg, Toast.LENGTH_LONG)
                                }
                            )
                        }
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("continue_with_google_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color(0xFF4285F4),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Connecting Google...",
                                color = Color(0xFF1F1F1F),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "G",
                                    color = Color(0xFF4285F4),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Continue with Google",
                                color = Color(0xFF1F1F1F),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = {
                        if (!isLoading) {
                            lastStatusMessage = null
                            launchBrowserGoogleSignIn(
                                context = context,
                                scope = coroutineScope,
                                onLoadingChanged = { isLoading = it },
                                onAuthSessionReady = {
                                    clearOnNextTry = false
                                    onAuthSessionReady()
                                },
                                onError = { msg ->
                                    lastStatusMessage = msg
                                    AppSafety.safeToast(context, msg, Toast.LENGTH_LONG)
                                }
                            )
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.testTag("browser_google_signin_btn")
                ) {
                    Text(
                        text = "Having trouble? Sign in via Browser",
                        color = AuroraEmerald,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "By continuing, you agree to Vibza Terms of Service and confirm that you have read our Privacy Policy.",
                    color = TikTokMutedGray,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF34A853),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = TikTokWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
