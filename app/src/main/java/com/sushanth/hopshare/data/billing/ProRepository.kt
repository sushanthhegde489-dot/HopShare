package com.sushanth.hopshare.data.billing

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
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * "HopShare Pro": a one-time Google Play purchase that removes ads.
 * Google Play is the source of truth; a local flag only avoids an ad flash on start-up.
 */
interface ProRepository {
    val isPro: StateFlow<Boolean>
    /** Localised price from Play (e.g. "₹99.00"), or null until the product loads. */
    val price: StateFlow<String?>
    /** One-off messages for the user (purchase done, failed, pending...). */
    val messages: SharedFlow<String>
    fun connect()
    fun launchPurchase(activity: Activity)
    fun restorePurchases()
    /** Restore started from a button: also tells the user what was found. */
    fun restorePurchasesFromUser() = restorePurchases()
}

/** Fallback when Play Billing is unavailable (tests, no context). Never Pro, never sells. */
class NoOpProRepository : ProRepository {
    override val isPro: StateFlow<Boolean> = MutableStateFlow(false)
    override val price: StateFlow<String?> = MutableStateFlow(null)
    override val messages: SharedFlow<String> = MutableSharedFlow()
    override fun connect() = Unit
    override fun launchPurchase(activity: Activity) = Unit
    override fun restorePurchases() = Unit
}

/** A purchase as the entitlement logic sees it, so the rule can be unit-tested without Play. */
data class OwnedProduct(val productIds: List<String>, val isPurchased: Boolean, val isAcknowledged: Boolean)

object ProEntitlement {
    /** Pro only for a completed (not pending) purchase of [productId]. */
    fun ownsPro(purchases: List<OwnedProduct>, productId: String): Boolean =
        purchases.any { it.isPurchased && productId in it.productIds }

    /** Completed purchases that still need acknowledging (Play refunds them after 3 days otherwise). */
    fun needsAcknowledge(purchase: OwnedProduct): Boolean = purchase.isPurchased && !purchase.isAcknowledged
}

class PlayBillingProRepository(
    context: Context,
    private val productId: String
) : ProRepository {

    private val appContext = context.applicationContext
    private val cache = appContext.getSharedPreferences("hopshare_pro", Context.MODE_PRIVATE)

    private val _isPro = MutableStateFlow(cache.getBoolean(KEY_IS_PRO, false))
    override val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    private val _price = MutableStateFlow<String?>(null)
    override val price: StateFlow<String?> = _price.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val messages: SharedFlow<String> = _messages.asSharedFlow()

    @Volatile private var productDetails: ProductDetails? = null
    private val connecting = java.util.concurrent.atomic.AtomicBoolean(false)
    @Volatile private var userRequestedRestore = false

    private val purchasesListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> handlePurchases(purchases.orEmpty(), fromUserAction = true)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> restorePurchases()
            BillingClient.BillingResponseCode.USER_CANCELED -> Unit
            else -> _messages.tryEmit("Purchase failed. Please try again.")
        }
    }

    private val client: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(purchasesListener)
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    override fun connect() {
        if (client.isReady) {
            onConnected()
            return
        }
        if (!connecting.compareAndSet(false, true)) return // onCreate and onResume both ask on cold start
        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                connecting.set(false)
                if (result.responseCode == BillingClient.BillingResponseCode.OK) onConnected()
            }

            override fun onBillingServiceDisconnected() = Unit // auto-reconnect is enabled
        })
    }

    private fun onConnected() {
        queryProduct()
        restorePurchases()
    }

    private fun queryProduct() {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(productId)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            )
            .build()
        client.queryProductDetailsAsync(params) { result, details ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) return@queryProductDetailsAsync
            val product = details.productDetailsList.firstOrNull { it.productId == productId }
            productDetails = product
            _price.value = product?.oneTimePurchaseOfferDetails?.formattedPrice
        }
    }

    /** Called by the Settings button; reports the outcome to the user. */
    override fun restorePurchasesFromUser() {
        userRequestedRestore = true
        restorePurchases()
    }

    override fun restorePurchases() {
        if (!client.isReady) {
            connect()
            return
        }
        if (productDetails == null) queryProduct() // e.g. first connection happened offline
        val params = QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build()
        client.queryPurchasesAsync(params) { result, purchases ->
            val manual = userRequestedRestore
            userRequestedRestore = false
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases, fromUserAction = false)
                if (manual) {
                    _messages.tryEmit(if (_isPro.value) "Pro restored. Ads are off." else "No HopShare Pro purchase found on this Google account.")
                }
            } else if (manual) {
                _messages.tryEmit("Couldn't reach Google Play. Try again later.")
            }
        }
    }

    override fun launchPurchase(activity: Activity) {
        val details = productDetails
        if (!client.isReady || details == null) {
            _messages.tryEmit("Google Play isn't ready yet. Check your connection and try again.")
            connect()
            return
        }
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(
                listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build())
            )
            .build()
        client.launchBillingFlow(activity, flowParams)
    }

    private fun handlePurchases(purchases: List<Purchase>, fromUserAction: Boolean) {
        val owned = purchases.map { it.toOwned() }
        val nowPro = ProEntitlement.ownsPro(owned, productId)
        setPro(nowPro)

        purchases.forEach { purchase ->
            if (productId in purchase.products && ProEntitlement.needsAcknowledge(purchase.toOwned())) {
                val ack = AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
                client.acknowledgePurchase(ack) { }
            }
        }

        if (fromUserAction) {
            val pending = purchases.any { productId in it.products && it.purchaseState == Purchase.PurchaseState.PENDING }
            when {
                // Not gated on wasPro: an onResume restore can land first and flip the flag already.
                nowPro -> _messages.tryEmit("Thanks for supporting HopShare! Ads are now off.")
                pending -> _messages.tryEmit("Payment pending. Pro unlocks once Google Play confirms it.")
            }
        }
    }

    private fun setPro(value: Boolean) {
        _isPro.value = value
        cache.edit().putBoolean(KEY_IS_PRO, value).apply()
    }

    private fun Purchase.toOwned() = OwnedProduct(
        productIds = products,
        isPurchased = purchaseState == Purchase.PurchaseState.PURCHASED,
        isAcknowledged = isAcknowledged
    )

    private companion object {
        const val KEY_IS_PRO = "is_pro"
    }
}
