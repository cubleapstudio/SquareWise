package com.chesscub.data

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

object ProductIds {
    const val KINGDOM_PASS_LIFETIME = "kingdom_pass_lifetime"
}

sealed interface PurchaseOutcome {
    data object Purchased : PurchaseOutcome
    data object Pending : PurchaseOutcome
    data object Cancelled : PurchaseOutcome
    data class Error(val message: String) : PurchaseOutcome
}

interface BillingGateway {
    val localizedPrice: StateFlow<String?>
    suspend fun refreshProductDetails()
    suspend fun launchKingdomPassPurchase(activity: Activity?): PurchaseOutcome
    suspend fun restorePurchases(): Boolean
}
