package com.bhakti.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.sp
import com.bhakti.app.core.ui.CosmicBackdrop
import com.bhakti.app.core.ui.DeityFan
import com.bhakti.app.core.ui.MandalaMotif
import com.bhakti.app.feature.profile.LegalLinks
import com.bhakti.app.ui.theme.Ink
import com.bhakti.app.ui.theme.Marigold
import com.bhakti.app.ui.theme.SaffronDeep
import com.bhakti.app.ui.theme.Starlight
import com.bhakti.app.ui.theme.Vermilion
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.bhakti.app.BuildConfig
import com.bhakti.app.core.di.LocalAppContainer
import com.bhakti.app.core.navigation.Routes
import com.bhakti.app.core.ui.findActivity
import com.bhakti.app.data.model.AuthMethod
import com.bhakti.app.data.model.User
import com.bhakti.app.data.repository.SignInCancelledException
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * First-run sign-in. With subscriptions on, the user signs in with Google so
 * their subscription follows their account across reinstalls and phones.
 * With subscriptions off, there's no account at all - only a name.
 */
@Composable
fun AuthScreen(navController: NavHostController) {
    if (BuildConfig.SUBSCRIPTIONS_ENABLED) GoogleSignIn(navController) else NameOnlyWelcome(navController)
}

@Composable
private fun GoogleSignIn(navController: NavHostController) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var signingIn by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun signIn() {
        val activity = context.findActivity() ?: return
        if (signingIn) return
        signingIn = true
        error = null
        scope.launch {
            container.authRepository.signInWithGoogle(activity)
                .onSuccess { user ->
                    container.sessionManager.signIn(user)
                    navController.navigate(Routes.AFTER_ONBOARDING) { popUpTo(Routes.AUTH) { inclusive = true } }
                }
                .onFailure { if (it !is SignInCancelledException) error = it.message }
            signingIn = false
        }
    }

    val mandalaTurn by rememberInfiniteTransition(label = "authMandala").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 60000, easing = LinearEasing)),
        label = "authMandalaRotation"
    )

    CosmicBackdrop {
        MandalaMotif(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 90.dp)
                .size(360.dp)
                .graphicsLayer { rotationZ = mandalaTurn },
            color = Marigold,
            alpha = 0.16f,
            petals = 16
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.6f))
            DeityFan(cardWidth = 112.dp, modifier = Modifier.height(190.dp))
            Spacer(Modifier.height(36.dp))

            Text(
                "Bhakti",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                color = Starlight
            )
            Text(
                "Your daily devotion, in one app.",
                style = MaterialTheme.typography.bodyLarge,
                color = Starlight.copy(alpha = 0.78f),
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 18.dp)
            ) {
                listOf("🛕 Pooja", "📿 Naam Japa", "🕉️ Mantras").forEach { FeaturePill(it) }
            }

            Spacer(Modifier.weight(1f))

            GoogleButton(loading = signingIn, onClick = { signIn() })

            error?.let {
                Surface(
                    color = Vermilion.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Text(
                        it,
                        color = Starlight,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Text(
                legalLine(),
                style = MaterialTheme.typography.bodySmall,
                color = Starlight.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp)
            )
            Text(
                "Your routine and japa progress stay on this phone.",
                style = MaterialTheme.typography.bodySmall,
                color = Starlight.copy(alpha = 0.5f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun FeaturePill(label: String) {
    Surface(
        color = Starlight.copy(alpha = 0.1f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, Starlight.copy(alpha = 0.18f))
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = Starlight.copy(alpha = 0.9f),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

/** White pill in Google's sign-in button style (light theme, neutral "G" mark). */
@Composable
private fun GoogleButton(loading: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = !loading,
        color = Color.White,
        shape = RoundedCornerShape(50),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (loading) {
                CircularProgressIndicator(color = SaffronDeep, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text("Signing in…", style = MaterialTheme.typography.titleMedium, color = Ink)
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .border(1.dp, Color(0xFFDADCE0), CircleShape)
                ) {
                    Text("G", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFF4285F4))
                }
                Spacer(Modifier.width(12.dp))
                Text("Continue with Google", style = MaterialTheme.typography.titleMedium, color = Ink)
            }
        }
    }
}

private fun legalLine(): AnnotatedString = buildAnnotatedString {
    val linkStyle = TextLinkStyles(SpanStyle(color = Marigold, textDecoration = TextDecoration.Underline))
    append("By continuing, you agree to our ")
    withLink(LinkAnnotation.Url(LegalLinks.TERMS, linkStyle)) { append("Terms") }
    append(" and ")
    withLink(LinkAnnotation.Url(LegalLinks.PRIVACY_POLICY, linkStyle)) { append("Privacy Policy") }
    append(".")
}

@Composable
private fun NameOnlyWelcome(navController: NavHostController) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }

    fun begin() {
        if (saving) return
        saving = true
        scope.launch {
            container.sessionManager.signIn(
                User(
                    id = "local-${UUID.randomUUID()}",
                    displayName = name.trim().ifBlank { "Bhakt" },
                    email = null,
                    phone = null,
                    authMethod = AuthMethod.LOCAL,
                    isNewAccount = true
                )
            )
            navController.navigate(Routes.AFTER_ONBOARDING) { popUpTo(Routes.AUTH) { inclusive = true } }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("🙏 Welcome to Bhakti", style = MaterialTheme.typography.displaySmall)
        Text(
            "What should we call you?",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp)
        )

        OutlinedTextField(
            value = name,
            onValueChange = { if (it.length <= 30) name = it },
            label = { Text("Your name") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { begin() }),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { begin() },
            enabled = !saving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        ) {
            Text("Begin my journey")
        }

        Text(
            "No account needed - your routine and japa progress stay on this phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp)
        )
    }
}
