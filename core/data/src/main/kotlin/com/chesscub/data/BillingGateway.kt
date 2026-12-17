package com.chesscub.data

object ProductIds {
    const val KINGDOM_PASS_LIFETIME = "kingdom_pass_lifetime"
}

sealed interface PurchaseOutcome {
    data object Purchased : PurchaseOutcome
    data object Pending : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    data class Error(val message: String) : PurchaseOutcome
}

/**
 * Billing abstraction wrapping Google Play Billing Library 9.x `kingdom_pass_lifetime`.
 * Swap [LocalPlayBillingPreview] for the live BillingClient implementation once Play Console
 * product IDs and signing keys are configured.
 */
interface BillingGateway {
    suspend fun launchKingdomPassPurchase(): PurchaseOutcome
    suspend fun restorePurchases(): Boolean
}

class LocalPlayBillingPreview(
    private val progressRepo: AcademyProgressRepository,
) : BillingGateway {
    override suspend fun launchKingdomPassPurchase(): PurchaseOutcome {
        progressRepo.setKingdomPassUnlocked(true)
        return PurchaseOutcome.Purchased
    }

    override suspend fun restorePurchases(): Boolean =
        progressRepo.progress.value.kingdomPassUnlocked
}
