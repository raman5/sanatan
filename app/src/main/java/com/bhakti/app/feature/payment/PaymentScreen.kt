package com.bhakti.app.feature.payment

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.bhakti.app.core.ui.MandalaMotif
import com.bhakti.app.ui.theme.Marigold
import com.bhakti.app.ui.theme.Saffron
import com.bhakti.app.ui.theme.SaffronDeep
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.bhakti.app.core.di.LocalAppContainer
import com.bhakti.app.core.navigation.Routes
import com.bhakti.app.core.payments.PaymentCancelledException
import com.bhakti.app.core.payments.RazorpayCheckoutBridge
import com.bhakti.app.core.payments.rememberTrialEligible
import com.bhakti.app.core.ui.findActivity
import com.bhakti.app.data.model.BillingCycle
import com.bhakti.app.data.model.SubscriptionPlan
import kotlinx.coroutines.launch

@Composable
fun PaymentScreen(navController: NavHostController, planId: String) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var plan by remember {
        mutableStateOf(SubscriptionPlan.ALL.firstOrNull { it.id == planId } ?: SubscriptionPlan.ALL.first())
    }
    LaunchedEffect(planId) {
        val plans = container.contentRepository.subscriptionPlans()
        plan = plans.firstOrNull { it.id == planId } ?: plans.first()
        context.findActivity()?.let { RazorpayCheckoutBridge.preload(it) }
    }

    val session by container.sessionManager.state.collectAsState(initial = null)
    // The webhook can confirm the subscription even if the in-app callback is
    // lost (e.g. the app was killed during payment) - move on as soon as it does.
    LaunchedEffect(session?.hasActiveAccess) {
        if (session?.hasActiveAccess == true) goHome(navController)
    }

    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val period = if (plan.cycle == BillingCycle.MONTHLY) "month" else "year"
    val trial = rememberTrialEligible() && plan.hasTrial
    val amountToday = if (trial) plan.trialPriceRupees else plan.priceRupees

    fun pay() {
        val activity = context.findActivity() ?: return
        busy = true
        message = null
        scope.launch {
            val outcome = container.paymentRepository.startSubscription(plan.id)
                .mapCatching { ticket ->
                    RazorpayCheckoutBridge.pay(
                        activity = activity,
                        ticket = ticket,
                        description = if (trial) "${plan.trialDays}-day trial, then ₹${plan.priceRupees}/$period"
                            else "${plan.label} plan - ₹${plan.priceRupees}/$period",
                        email = session?.user?.email,
                        name = session?.user?.displayName
                    ).getOrThrow()
                }
                .mapCatching { result -> container.paymentRepository.verifySubscription(result).getOrThrow() }
            busy = false
            outcome
                .onSuccess { entitlement ->
                    if (entitlement.isActive()) goHome(navController)
                    else message = "Payment received - activating your plan. This can take a minute."
                }
                .onFailure { if (it !is PaymentCancelledException) message = it.message }
        }
    }

    // With a trial the first plan charge is when the trial ends; without one, a cycle from today.
    val firstChargeDate = remember(plan.cycle, trial, plan.trialDays) {
        val date = when {
            trial -> LocalDate.now().plusDays(plan.trialDays.toLong())
            plan.cycle == BillingCycle.MONTHLY -> LocalDate.now().plusMonths(1)
            else -> LocalDate.now().plusYears(1)
        }
        date.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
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
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 150.dp)
        ) {
            IconButton(onClick = { navController.popBackStack() }, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Review & pay",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
            )

            PlanSummaryCard(
                headline = if (trial) "${plan.trialDays}-day trial" else "Bhakti ${plan.label}",
                price = amountToday,
                priceSuffix = if (trial) " today" else " / $period",
                footnote = if (trial) "Then ₹${plan.priceRupees} / $period by AutoPay"
                    else "Pooja · Naam Japa · Mantras · Wallpapers · Progress"
            )

            Text(
                "What happens next",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 26.dp, bottom = 12.dp)
            )
            if (trial) {
                TimelineStep(
                    title = "Today",
                    detail = "Pay ₹${plan.trialPriceRupees} and set up AutoPay. Bhakti unlocks right away.",
                    highlighted = true
                )
                TimelineStep(
                    title = firstChargeDate,
                    detail = "Your trial ends. ₹${plan.priceRupees} is charged by AutoPay, then every $period."
                )
                TimelineStep(
                    title = "Before $firstChargeDate",
                    detail = "Cancel in Profile and you won't be charged ₹${plan.priceRupees}.",
                    isLast = true
                )
            } else {
                TimelineStep(
                    title = "Today",
                    detail = "Pay ₹${plan.priceRupees}. Bhakti unlocks right away.",
                    highlighted = true
                )
                TimelineStep(
                    title = firstChargeDate,
                    detail = "Renews at ₹${plan.priceRupees} by AutoPay. You're notified before each charge."
                )
                TimelineStep(
                    title = "Any time",
                    detail = "Cancel in Profile. You keep access until the period you paid for ends.",
                    isLast = true
                )
            }

            Text(
                "Pay with",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 22.dp, bottom = 10.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MethodChip(Icons.Filled.QrCode2, "UPI AutoPay")
                MethodChip(Icons.Filled.CreditCard, "Cards")
                MethodChip(Icons.Filled.AccountBalance, "Net banking")
            }

            message?.let {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp)
                ) {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = { pay() },
                    enabled = !busy,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (trial) "Pay ₹$amountToday & start trial" else "Pay ₹$amountToday securely",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                Text(
                    "Payments are processed by Razorpay. We never see your card or UPI details.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PlanSummaryCard(headline: String, price: Int, priceSuffix: String, footnote: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(SaffronDeep, Saffron, Marigold)))
    ) {
        MandalaMotif(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 50.dp)
                .size(170.dp),
            color = Color.White,
            alpha = 0.18f,
            petals = 12
        )
        Column(Modifier.padding(20.dp)) {
            Text(headline, style = MaterialTheme.typography.titleMedium, color = Color.White.copy(alpha = 0.9f))
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 6.dp)) {
                Text("₹$price", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    priceSuffix,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            Text(
                footnote,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun TimelineStep(title: String, detail: String, highlighted: Boolean = false, isLast: Boolean = false) {
    val primary = MaterialTheme.colorScheme.primary
    Row(Modifier.height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(24.dp)) {
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(if (highlighted) primary else MaterialTheme.colorScheme.outlineVariant)
            )
            if (!isLast) {
                Box(
                    Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Column(
            Modifier
                .padding(start = 12.dp, bottom = if (isLast) 0.dp else 16.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) primary else MaterialTheme.colorScheme.onBackground
            )
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MethodChip(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun goHome(navController: NavHostController) {
    navController.navigate(Routes.HOME) {
        popUpTo(Routes.PAYWALL) { inclusive = true }
        launchSingleTop = true
    }
}
