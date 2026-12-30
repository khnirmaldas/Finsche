package com.finsche.app.ui.screens.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnknownException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.finsche.app.BuildConfig
import com.finsche.app.R
import com.finsche.app.core.supabase.SupabaseConfig
import com.finsche.app.core.theme.FinscheAdaptiveColors
import com.finsche.app.core.theme.FinscheBlue
import com.finsche.app.core.theme.FinscheBlueSoft
import com.finsche.app.core.theme.FinscheTeal
import com.finsche.app.core.theme.FinscheTealSoft
import com.finsche.app.core.theme.LocalFinscheDarkTheme
import com.finsche.app.ui.components.PrimaryGradientButton
import com.finsche.app.ui.components.glass.GlassCard
import com.finsche.app.ui.components.glass.GlassDialog
import com.finsche.app.ui.components.glass.GlassTextField
import com.finsche.app.ui.components.glass.LiquidGlassLevel
import com.finsche.app.ui.components.glass.liquidGlassSurface
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private const val GOOGLE_AUTH_LOG_TAG = "FinscheGoogleAuth"

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AuthScreen(
    viewModel: AuthViewModel,
    onAuthenticated: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showEmailForm by remember { mutableStateOf(false) }
    var isCreateAccount by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var isGoogleSignInInProgress by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    LaunchedEffect(state.isSuccess) {
        if (state.isSuccess) {
            onAuthenticated()
        }
    }

    val isDark = LocalFinscheDarkTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
    ) {
        // Subtle bottom brand wave matching UI showcase
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, h * 0.90f)
                cubicTo(w * 0.35f, h * 0.84f, w * 0.70f, h * 0.95f, w, h * 0.88f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path,
                brush = Brush.horizontalGradient(
                    if (isDark) listOf(FinscheBlue.copy(alpha = 0.22f), FinscheTeal.copy(alpha = 0.20f))
                    else listOf(FinscheBlueSoft, FinscheTealSoft)
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Image(
                painter = painterResource(
                    id = if (isDark) R.drawable.finsche_logo_dark
                    else R.drawable.finsche_logo_light
                ),
                contentDescription = "Finsche — Your Money, Organized",
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .height(92.dp),
                contentScale = ContentScale.Fit
            )

            Spacer(Modifier.height(22.dp))
            Text(
                text = if (isCreateAccount && showEmailForm) "Create Your Account" else "Get Started with Finsche",
                style = MaterialTheme.typography.headlineMedium,
                color = FinscheAdaptiveColors.heading,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Track, plan and grow your money all in one place.",
                style = MaterialTheme.typography.bodyMedium,
                color = FinscheAdaptiveColors.subText,
                textAlign = TextAlign.Center
            )

            if (!viewModel.isSupabaseConfigured) {
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = FinscheAdaptiveColors.blueSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = FinscheBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Running in Local Mode. Add Supabase keys in local.properties to enable cloud sync & Google OAuth.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FinscheAdaptiveColors.heading
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            if (!showEmailForm) {
                // Google OAuth button
                GlassCard(
                    onClick = {
                        if (state.isLoading || state.isCooldownActive || isGoogleSignInInProgress) return@GlassCard
                        if (!viewModel.isGoogleOAuthAvailable) {
                            val reason = when {
                                !SupabaseConfig.isConfigured ->
                                    "SUPABASE_URL or SUPABASE_ANON_KEY is missing or invalid in local.properties."
                                SupabaseConfig.googleWebClientId.isBlank() ->
                                    "GOOGLE_WEB_CLIENT_ID is empty in local.properties."
                                else ->
                                    "GOOGLE_WEB_CLIENT_ID must end with .apps.googleusercontent.com."
                            }
                            if (BuildConfig.DEBUG) {
                                Log.w(GOOGLE_AUTH_LOG_TAG, "stage=config_check failed reason=$reason")
                            }
                            viewModel.showError(
                                "Google OAuth config error: $reason Use Email sign-in for now."
                            )
                        } else {
                            scope.launch {
                                isGoogleSignInInProgress = true
                                var stage = "init"
                                try {
                                    viewModel.clearMessages()
                                    val activityContext = context.findActivity() ?: context
                                    if (BuildConfig.DEBUG) {
                                        Log.d(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=request_start hasActivity=${activityContext is Activity} filterByAuthorizedAccounts=false autoSelect=false hasNonce=false"
                                        )
                                    }
                                    val credManager = CredentialManager.create(activityContext)
                                    val option = GetGoogleIdOption.Builder()
                                        .setFilterByAuthorizedAccounts(false)
                                        .setServerClientId(SupabaseConfig.googleWebClientId)
                                        .build()
                                    val request = GetCredentialRequest.Builder()
                                        .addCredentialOption(option)
                                        .build()
                                    stage = "get_credential"
                                    val result = credManager.getCredential(activityContext, request)
                                    stage = "parse_token"
                                    if (BuildConfig.DEBUG) {
                                        Log.d(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=credential_received type=${result.credential.type}"
                                        )
                                    }
                                    val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                                    stage = "supabase_exchange"
                                    if (BuildConfig.DEBUG) {
                                        Log.d(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=supabase_exchange_start hasDisplayName=${!googleCred.displayName.isNullOrBlank()} hasId=${googleCred.id.isNotBlank()}"
                                        )
                                    }
                                    viewModel.signInWithGoogleToken(
                                        idToken = googleCred.idToken,
                                        displayName = googleCred.displayName,
                                        email = googleCred.id
                                    )
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: GetCredentialCancellationException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.w(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name} type=${e.type} message=${e.message}"
                                        )
                                    }
                                    viewModel.showError("Google Sign-In was cancelled.")
                                } catch (e: NoCredentialException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.w(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name} type=${e.type} message=${e.message}"
                                        )
                                    }
                                    viewModel.showError(
                                        "No Google credentials available. If the account picker did not appear, verify that package com.finsche.app and this build's SHA-1 are registered as an Android OAuth 2.0 client in Google Cloud Console (check Logcat tag Auth for code [28444])."
                                    )
                                } catch (e: GetCredentialProviderConfigurationException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.e(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name} type=${e.type} message=${e.message}"
                                        )
                                    }
                                    viewModel.showError(
                                        "Google Sign-In provider is not configured on this device. Ensure Google Play Services is up to date."
                                    )
                                } catch (e: GetCredentialUnsupportedException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.e(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name} type=${e.type} message=${e.message}"
                                        )
                                    }
                                    viewModel.showError("Google Sign-In is not supported on this device.")
                                } catch (e: GetCredentialInterruptedException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.w(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name} type=${e.type} message=${e.message}"
                                        )
                                    }
                                    viewModel.showError("Google Sign-In was interrupted. Please try again.")
                                } catch (e: GetCredentialUnknownException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.e(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name} type=${e.type}"
                                        )
                                    }
                                    viewModel.showError("Google Sign-In failed unexpectedly. Please try again.")
                                } catch (e: GetCredentialException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.e(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name} type=${e.type}"
                                        )
                                    }
                                    viewModel.showError("Google Sign-In could not be completed. Please try again.")
                                } catch (e: GoogleIdTokenParsingException) {
                                    if (BuildConfig.DEBUG) {
                                        Log.e(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name}"
                                        )
                                    }
                                    viewModel.showError("Received an invalid Google Sign-In response.")
                                } catch (e: Exception) {
                                    if (BuildConfig.DEBUG) {
                                        Log.e(
                                            GOOGLE_AUTH_LOG_TAG,
                                            "stage=$stage exception=${e::class.java.name}"
                                        )
                                    }
                                    viewModel.showError("Google Sign-In failed. Please try again.")
                                } finally {
                                    isGoogleSignInInProgress = false
                                }
                            }
                        }
                    },
                    level = LiquidGlassLevel.Medium,
                    cornerRadius = 16.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("G", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color(0xFF4285F4))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            if (state.isCooldownActive) "Retry in ${state.cooldownSecondsRemaining}s" else "Continue with Google",
                            style = MaterialTheme.typography.labelLarge,
                            color = FinscheAdaptiveColors.heading
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                GlassCard(
                    onClick = {
                        isCreateAccount = false
                        showEmailForm = true
                        viewModel.clearMessages()
                    },
                    level = LiquidGlassLevel.Medium,
                    cornerRadius = 16.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.Email, contentDescription = null, tint = FinscheAdaptiveColors.heading, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Continue with Email",
                            style = MaterialTheme.typography.labelLarge,
                            color = FinscheAdaptiveColors.heading
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = FinscheAdaptiveColors.cardBorder)
                    Text("  or  ", style = MaterialTheme.typography.bodySmall, color = FinscheAdaptiveColors.mutedText)
                    HorizontalDivider(modifier = Modifier.weight(1f), color = FinscheAdaptiveColors.cardBorder)
                }
                Spacer(Modifier.height(12.dp))

                TextButton(
                    onClick = {
                        isCreateAccount = true
                        showEmailForm = true
                        viewModel.clearMessages()
                    }
                ) {
                    Text(
                        "Create New Account",
                        color = FinscheAdaptiveColors.heading,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            } else {
                // Email Sign-In / Sign-Up Form inside frosted glass container
                GlassCard(
                    level = LiquidGlassLevel.Medium,
                    cornerRadius = 22.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (isCreateAccount) {
                            GlassTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("Full Name") },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) }
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        GlassTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text("Email Address") },
                            leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                        )
                        Spacer(Modifier.height(12.dp))

                        GlassTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                        )

                        if (!isCreateAccount) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { showForgotDialog = true }) {
                                    Text("Forgot password?", color = FinscheAdaptiveColors.indigoAccent, fontSize = 13.sp)
                                }
                            }
                        } else {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Minimum 8 characters with letters and numbers",
                                style = MaterialTheme.typography.labelSmall,
                                color = FinscheAdaptiveColors.mutedText
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        PrimaryGradientButton(
                            text = when {
                                state.isCooldownActive -> "Retry in ${state.cooldownSecondsRemaining}s"
                                isCreateAccount -> "Create Account"
                                else -> "Sign In"
                            },
                            enabled = !state.isLoading && !state.isCooldownActive,
                            onClick = {
                                if (isCreateAccount) {
                                    viewModel.signUpWithEmail(fullName, email, password)
                                } else {
                                    viewModel.signInWithEmail(email, password)
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (isCreateAccount) "Already have an account?" else "New to Finsche?",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinscheAdaptiveColors.subText
                    )
                    TextButton(onClick = {
                        isCreateAccount = !isCreateAccount
                        viewModel.clearMessages()
                    }) {
                        Text(
                            if (isCreateAccount) "Sign In" else "Create Account",
                            fontWeight = FontWeight.Bold,
                            color = FinscheAdaptiveColors.heading
                        )
                    }
                }
                TextButton(onClick = {
                    showEmailForm = false
                    viewModel.clearMessages()
                }) {
                    Text("Back to all options", color = FinscheAdaptiveColors.mutedText)
                }
            }

            if (state.isLoading) {
                Spacer(Modifier.height(12.dp))
                CircularProgressIndicator(color = FinscheTeal, modifier = Modifier.size(28.dp))
            }

            state.error?.let { err ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = FinscheAdaptiveColors.expenseSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = FinscheAdaptiveColors.expenseText,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            state.infoMessage?.let { msg ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = FinscheAdaptiveColors.tealSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = FinscheAdaptiveColors.heading,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = "By continuing, you agree to our Terms & Privacy Policy.\nYour financial data stays private and encrypted.",
                style = MaterialTheme.typography.bodySmall,
                color = FinscheAdaptiveColors.mutedText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showForgotDialog) {
        var resetEmail by remember { mutableStateOf(email) }
        GlassDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Reset Password") },
            text = {
                GlassTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Email Address") }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isLoading && !state.isCooldownActive,
                    onClick = {
                        viewModel.sendPasswordReset(resetEmail)
                        showForgotDialog = false
                    }
                ) {
                    Text(
                        if (state.isCooldownActive) "Wait ${state.cooldownSecondsRemaining}s" else "Send Link",
                        color = FinscheAdaptiveColors.indigoAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel", color = FinscheAdaptiveColors.subText)
                }
            }
        )
    }
}
