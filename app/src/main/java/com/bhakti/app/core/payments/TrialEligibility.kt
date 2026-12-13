package com.bhakti.app.core.payments

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.bhakti.app.core.di.LocalAppContainer
import com.bhakti.app.data.repository.Entitlement
import kotlinx.coroutines.flow.flowOf

/**
 * Whether the signed-in account can still start a trial. The server enforces
 * one trial per account (functions/index.js hasUsedTrial); this only decides
 * what the paywall and payment screens offer.
 */
@Composable
fun rememberTrialEligible(): Boolean {
    val container = LocalAppContainer.current
    val session by container.sessionManager.state.collectAsState(initial = null)
    val uid = session?.user?.id
    val entitlementFlow = remember(uid) {
        if (uid != null && uid == container.authRepository.currentUserId()) {
            container.paymentRepository.entitlement(uid)
        } else {
            flowOf(Entitlement.NONE)
        }
    }
    val entitlement by entitlementFlow.collectAsState(initial = Entitlement.NONE)
    return !entitlement.trialUsed
}
