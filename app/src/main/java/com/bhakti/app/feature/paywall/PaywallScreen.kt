package com.bhakti.app.feature.paywall

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.bhakti.app.BuildConfig
import com.bhakti.app.core.di.LocalAppContainer
import com.bhakti.app.core.navigation.Routes
import com.bhakti.app.core.payments.EntitlementSync
import com.bhakti.app.core.payments.rememberTrialEligible
import com.bhakti.app.core.ui.DeityFan
import com.bhakti.app.core.ui.IconBadge
import com.bhakti.app.core.ui.MandalaMotif
import com.bhakti.app.data.model.BillingCycle
import com.bhakti.app.data.model.Deity
import com.bhakti.app.data.model.Subscription
import com.bhakti.app.data.model.SubscriptionPlan
import com.bhakti.app.data.model.SubscriptionStatus
import com.bhakti.app.feature.home.RoutineModule
import com.bhakti.app.ui.theme.Marigold
import com.bhakti.app.ui.theme.Saffron
import com.bhakti.app.ui.theme.SaffronDeep
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private data class Benefit(val icon: ImageVector, val tint: Color, val title: String, val detail: String)

/** What a subscription unlocks - the Home routine, in Home's own icons and colours. */
private val benefits = listOf(
    Benefit(RoutineModule.POOJA.icon, RoutineModule.POOJA.tint, "Daily Pooja", "Ring the bell, offer flowers, water and milk"),
    Benefit(RoutineModule.NAAM_JAPA.icon, RoutineModule.NAAM_JAPA.tint, "Naam Japa", "A 108-bead mala, chanted aloud in Hindi"),
    Benefit(RoutineModule.MANTRA.icon, RoutineModule.MANTRA.tint, "Daily mantra", "With its meaning and its own japa counter"),
    Benefit(RoutineModule.WALLPAPER.icon, RoutineModule.WALLPAPER.tint, "Wallpapers & status", "Fresh devotional art to set and share"),
    Benefit(Icons.Filled.Insights, Saffron, "Your progress", "Streaks plus weekly and monthly tracking")
)

private val SubscriptionPlan.period: String get() = if (cycle == BillingCycle.MONTHLY) "month" else "year"

@Composable
fun PaywallScreen(navController: NavHostController) {
    val container = LocalAppContainer.current
    val scope = rememberCoroutineScope()
    // Seeded with the bundled defaults so the screen isn't empty while plans load,
    // then replaced with whatever the backend actually configures (see
    // ContentRepository.subscriptionPlans) - pricing changes need no app release.
    var plans by remember { mutableStateOf(SubscriptionPlan.ALL) }
    var selectedPlan by remember {
        mutableStateOf(SubscriptionPlan.ALL.firstOrNull { it.cycle == BillingCycle.ANNUAL } ?: SubscriptionPlan.ALL.first())
    }
    LaunchedEffect(Unit) {
        plans = container.contentRepository.subscriptionPlans()
        selectedPlan = plans.firstOrNull { it.cycle == BillingCycle.ANNUAL } ?: plans.first()
    }

    // An existing subscription (reinstall, new phone, or a payment confirmed by
    // the webhook after the app was closed) lets the user straight in.
    val session by container.sessionManager.state.collectAsState(initial = null)
    LaunchedEffect(session?.hasActiveAccess) {
        if (session?.hasActiveAccess == true) {
            navController.navigate(Routes.HOME) { popUpTo(Routes.PAYWALL) { inclusive = true } }
        }
    }

    val trialEligible = rememberTrialEligible()
    val trial = trialEligible && selectedPlan.hasTrial

    // Annual's saving against paying monthly for a year, e.g. 599 vs 12 x 99 -> 49%.
    val monthlyPrice = plans.firstOrNull { it.cycle == BillingCycle.MONTHLY }?.priceRupees
    fun savingPercent(plan: SubscriptionPlan): Int? {
        if (plan.cycle != BillingCycle.ANNUAL || monthlyPrice == null || monthlyPrice <= 0) return null
        val fullYear = monthlyPrice * 12
        return ((fullYear - plan.priceRupees) * 100 / fullYear).takeIf { it > 0 }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 170.dp)
        ) {
            PaywallHeader()

            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(
                    if (trial) "Try Bhakti for ₹${selectedPlan.trialPriceRupees}" else "Unlock your daily devotion",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Text(
                    if (trial) "${selectedPlan.trialDays} days of everything on your Home. Cancel any time before it ends."
                    else "Everything on your Home, every day.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
                )

                benefits.forEach { BenefitRow(it) }

                Text(
                    "Choose your plan",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 20.dp, bottom = 14.dp)
                )
                plans.forEach { plan ->
                    PlanCard(
                        plan = plan,
                        selected = plan.id == selectedPlan.id,
                        savingPercent = savingPercent(plan),
                        showTrial = trialEligible && plan.hasTrial,
                        onSelect = { selectedPlan = plan }
                    )
                }

                session?.user?.email?.let { email ->
                    TextButton(
                        onClick = {
                            scope.launch {
                                container.authRepository.signOut()
                                container.sessionManager.signOut()
                                navController.navigate(Routes.AUTH) { popUpTo(Routes.PAYWALL) { inclusive = true } }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Text(
                            "Signed in as $email · Switch account",
                            style = MaterialTheme.typography.labelMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (BuildConfig.DEBUG) {
                    TextButton(
                        onClick = {
                            scope.launch {
                                val renewalDate = when (selectedPlan.cycle) {
                                    BillingCycle.MONTHLY -> LocalDate.now().plusMonths(1)
                                    BillingCycle.ANNUAL -> LocalDate.now().plusYears(1)
                                }
                                container.sessionManager.saveSubscription(
                                    Subscription(
                                        planId = selectedPlan.id,
                                        status = SubscriptionStatus.ACTIVE,
                                        renewalDateIso = renewalDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                                        mandateId = EntitlementSync.DEBUG_SKIP
                                    )
                                )
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.PAYWALL) { inclusive = true }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Skip payment (debug build only)")
                    }
                }
            }
        }

        CheckoutBar(
            plan = selectedPlan,
            trial = trial,
            onContinue = { navController.navigate(Routes.payment(selectedPlan.id)) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun PaywallHeader() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
            .background(
                Brush.verticalGradient(listOf(SaffronDeep, Saffron, Marigold)),
                RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)
            )
    ) {
        MandalaMotif(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-30).dp)
                .size(260.dp),
            color = Color.White,
            alpha = 0.16f,
            petals = 14
        )
        MandalaMotif(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-60).dp, y = 50.dp)
                .size(180.dp),
            color = Color.White,
            alpha = 0.1f,
            petals = 10
        )
        DeityFan(
            deities = listOf(Deity.RAM, Deity.HANUMAN, Deity.LAKSHMI),
            cardWidth = 104.dp,
            borderColor = Color.White,
            modifier = Modifier
                .align(Alignment.Center)
                .statusBarsPadding()
                .padding(top = 12.dp)
        )
    }
}

@Composable
private fun BenefitRow(benefit: Benefit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 7.dp)
    ) {
        IconBadge(icon = benefit.icon, tint = benefit.tint, size = 42.dp)
        Column(Modifier.padding(start = 14.dp)) {
            Text(benefit.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(benefit.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlanCard(plan: SubscriptionPlan, selected: Boolean, savingPercent: Int?, showTrial: Boolean, onSelect: () -> Unit) {
    val primary = MaterialTheme.colorScheme.primary
    Box(Modifier.padding(top = if (savingPercent != null) 10.dp else 0.dp, bottom = 12.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (selected) primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) primary else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Icon(
                    imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                    contentDescription = null,
                    tint = if (selected) primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(26.dp)
                )
                Column(
                    Modifier
                        .weight(1f)
                        .padding(start = 14.dp)
                ) {
                    Text(plan.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (plan.cycle == BillingCycle.ANNUAL) "Just ₹${plan.perMonthEquivalent} a month" else "Billed every month",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (showTrial) {
                        Text(
                            "₹${plan.trialPriceRupees} for the first ${plan.trialDays} days",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("₹${plan.priceRupees}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("per ${plan.period}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (savingPercent != null) {
            Surface(
                color = primary,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 16.dp, y = (-10).dp)
            ) {
                Text(
                    "BEST VALUE · SAVE $savingPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/** Pinned to the bottom so the call to action is always in reach while scrolling. */
@Composable
private fun CheckoutBar(plan: SubscriptionPlan, trial: Boolean, onContinue: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 16.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    if (trial) "Start ${plan.trialDays}-day trial for ₹${plan.trialPriceRupees}"
                    else "Continue · ₹${plan.priceRupees}/${plan.period}",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Text(
                if (trial) "Then ₹${plan.priceRupees}/${plan.period} by AutoPay · Cancel any time in Profile"
                else "Renews automatically · Cancel any time in Profile",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    "Secure payments by Razorpay",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
