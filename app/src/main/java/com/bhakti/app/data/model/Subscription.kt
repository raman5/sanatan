package com.bhakti.app.data.model

enum class BillingCycle { MONTHLY, ANNUAL }

data class SubscriptionPlan(
    val id: String,
    val cycle: BillingCycle,
    val label: String,
    val priceRupees: Int,
    val perMonthEquivalent: Int,
    val badge: String? = null,
    /** Trial before the first plan charge; 0 = no trial. Configured in Firestore. */
    val trialDays: Int = 0,
    /** Paid when the AutoPay mandate is set up, e.g. ₹1. */
    val trialPriceRupees: Int = 0
) {
    val hasTrial: Boolean get() = trialDays > 0

    companion object {
        val ALL = listOf(
            SubscriptionPlan(
                id = "monthly",
                cycle = BillingCycle.MONTHLY,
                label = "Monthly",
                priceRupees = 99,
                perMonthEquivalent = 99,
                trialDays = 7,
                trialPriceRupees = 1
            ),
            SubscriptionPlan(
                id = "annual",
                cycle = BillingCycle.ANNUAL,
                label = "Annual",
                priceRupees = 599,
                perMonthEquivalent = 599 / 12,
                badge = "Best value",
                trialDays = 7,
                trialPriceRupees = 1
            )
        )
    }
}

enum class SubscriptionStatus { NONE, TRIAL, ACTIVE, PAST_DUE, CANCELLED }

data class Subscription(
    val planId: String?,
    val status: SubscriptionStatus,
    val renewalDateIso: String?,
    val mandateId: String?,
    val trialAmountRupees: Int = 1
)
