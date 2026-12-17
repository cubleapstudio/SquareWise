package com.chesscub.data

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Production Google Play Billing Library 9.x implementation for `kingdom_pass_lifetime`.
 * Handles connection, localized product pricing, pending purchases, 3-day acknowledgement,
 * and startup entitlement restoration.
 */
class PlayBillingGateway(
    context: Context,
    private val settingsRepository: SettingsRepository,
) : BillingGateway, PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val purchaseMutex = Mutex()
    private var pendingPurchaseResult: CompletableDeferred<PurchaseOutcome>? = null
    private var cachedProductDetails: ProductDetails? = null

    private val _localizedPrice = MutableStateFlow<String?>(null)
    override val localizedPrice: StateFlow<String?> = _localizedPrice.asStateFlow()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .build(),
        )
        .build()

    override suspend fun refreshProductDetails() {
        if (!ensureConnected()) return
        val productList = listOf(
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(ProductIds.KINGDOM_PASS_LIFETIME)
                .setProductType(BillingClient.ProductType.INAPP)
                .build(),
        )
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()
        val result = billingClient.queryProductDetails(params)
        if (result.billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
            val details = result.productDetailsList?.firstOrNull()
            cachedProductDetails = details
            _localizedPrice.value = details?.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    override suspend fun launchKingdomPassPurchase(activity: Activity?): PurchaseOutcome {
        if (activity == null) {
            return PurchaseOutcome.Error("Unable to open Play Billing without an active screen.")
        }
        return purchaseMutex.withLock {
            if (!ensureConnected()) {
                return@withLock PurchaseOutcome.Error("Google Play Store is unavailable right now.")
            }
            if (cachedProductDetails == null) {
                refreshProductDetails()
            }
            val details = cachedProductDetails
                ?: return@withLock PurchaseOutcome.Error(
                    "Kingdom Pass product not found yet. Upload an internal test build and activate '${ProductIds.KINGDOM_PASS_LIFETIME}' in Play Console.",
                )

            val offerToken = details.oneTimePurchaseOfferDetails?.offerToken
            val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                .setProductDetails(details)
            if (offerToken != null) {
                productParamsBuilder.setOfferToken(offerToken)
            }

            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                .build()

            val deferred = CompletableDeferred<PurchaseOutcome>()
            pendingPurchaseResult = deferred

            val launchResult = withContext(Dispatchers.Main) {
                billingClient.launchBillingFlow(activity, flowParams)
            }
            if (launchResult.responseCode != BillingClient.BillingResponseCode.OK) {
                pendingPurchaseResult = null
                return@withLock PurchaseOutcome.Error(
                    launchResult.debugMessage.ifBlank { "Unable to launch Google Play Billing." },
                )
            }

            deferred.await()
        }
    }

    override suspend fun restorePurchases(): Boolean {
        if (!ensureConnected()) return false
        refreshProductDetails()

        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        val result = billingClient.queryPurchasesAsync(params)
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            return false
        }

        var unlocked = false
        for (purchase in result.purchasesList) {
            if (ProductIds.KINGDOM_PASS_LIFETIME in purchase.products) {
                if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                    acknowledgeIfNeeded(purchase)
                    unlocked = true
                }
            }
        }
        if (unlocked) {
            settingsRepository.setKingdomPassUnlocked(true)
        }
        return unlocked
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        val deferred = pendingPurchaseResult
        pendingPurchaseResult = null

        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val match = purchases?.firstOrNull {
                    ProductIds.KINGDOM_PASS_LIFETIME in it.products
                }
                if (match == null) {
                    deferred?.complete(PurchaseOutcome.Cancelled)
                    return
                }
                scope.launch {
                    val outcome = handlePurchase(match)
                    deferred?.complete(outcome)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                deferred?.complete(PurchaseOutcome.Cancelled)
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                scope.launch {
                    settingsRepository.setKingdomPassUnlocked(true)
                    deferred?.complete(PurchaseOutcome.Purchased)
                }
            }
            else -> {
                deferred?.complete(
                    PurchaseOutcome.Error(
                        billingResult.debugMessage.ifBlank { "Purchase failed (${billingResult.responseCode})." },
                    ),
                )
            }
        }
    }

    private suspend fun handlePurchase(purchase: Purchase): PurchaseOutcome {
        return when (purchase.purchaseState) {
            Purchase.PurchaseState.PURCHASED -> {
                acknowledgeIfNeeded(purchase)
                settingsRepository.setKingdomPassUnlocked(true)
                PurchaseOutcome.Purchased
            }
            Purchase.PurchaseState.PENDING -> PurchaseOutcome.Pending
            else -> PurchaseOutcome.Cancelled
        }
    }

    private suspend fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(params)
    }

    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) return true
        val connected = CompletableDeferred<Boolean>()
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    connected.complete(billingResult.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    if (!connected.isCompleted) connected.complete(false)
                }
            },
        )
        return connected.await()
    }
}
