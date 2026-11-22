package com.example.payment

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.example.BuildConfig
import com.razorpay.Checkout
import org.json.JSONObject

enum class DistributionBillingChannel(val code: String, val labelMal: String) {
    RAZORPAY_DIRECT_APK("RAZORPAY", "Direct APK / Razorpay ₹99 (UPI, Card, NetBanking)"),
    GOOGLE_PLAY_BILLING("GOOGLE_PLAY", "Google Play Billing (Play Store Release Channel)")
}

sealed interface PaymentCheckoutOutcome {
    data class RazorpaySuccess(
        val orderId: String,
        val paymentId: String,
        val signature: String
    ) : PaymentCheckoutOutcome

    data class PlayBillingSuccess(
        val orderId: String,
        val purchaseToken: String
    ) : PaymentCheckoutOutcome

    data class CancelledOrFailed(
        val code: Int,
        val message: String
    ) : PaymentCheckoutOutcome
}

object PaymentGatewayCoordinator {

    private const val TAG = "PaymentGateway"
    const val PLAY_PRODUCT_ID = "astra_full_jathakam_report_99"

    private var activeOrderId: String = ""
    private var outcomeListener: ((PaymentCheckoutOutcome) -> Unit)? = null

    fun preloadRazorpay(context: Context) {
        try {
            Checkout.preload(context.applicationContext)
        } catch (e: Throwable) {
            Log.w(TAG, "Razorpay preload skipped: ${e.message}")
        }
    }

    fun registerCheckoutCallback(listener: (PaymentCheckoutOutcome) -> Unit) {
        outcomeListener = listener
    }

    fun unregisterCheckoutCallback() {
        outcomeListener = null
    }

    fun startRazorpayCheckout(
        activity: Activity,
        orderId: String,
        serverKeyId: String,
        customerName: String,
        customerEmail: String,
        onLaunchError: (String) -> Unit
    ) {
        val resolvedKey = serverKeyId.ifBlank {
            try {
                BuildConfig.RAZORPAY_KEY_ID.takeUnless { it == "YOUR_RAZORPAY_KEY_ID" }.orEmpty()
            } catch (_: Throwable) {
                ""
            }
        }
        if (resolvedKey.isBlank() || resolvedKey == "YOUR_RAZORPAY_KEY_ID") {
            onLaunchError("Razorpay Key ID ക്രമീകരിച്ചിട്ടില്ല (.env അല്ലെങ്കിൽ ബാക്കെൻഡ് പരിശോധിക്കുക).")
            return
        }

        activeOrderId = orderId
        try {
            val checkout = Checkout()
            checkout.setKeyID(resolvedKey)
            val options = JSONObject().apply {
                put("name", "Astra Astrology Malayalam")
                put("description", "പൂർണ്ണ ജാതക റിപ്പോർട്ട് (Complete 14-Section PDF)")
                put("currency", "INR")
                put("amount", 9900) // Exact ₹99 in paise
                put("order_id", orderId)
                put("prefill", JSONObject().apply {
                    put("name", customerName.ifBlank { "Astra User" })
                    put("email", customerEmail)
                })
                put("theme", JSONObject().apply {
                    put("color", "#7A4E0D")
                })
            }
            checkout.open(activity, options)
        } catch (e: Exception) {
            Log.e(TAG, "Error starting Razorpay Checkout", e)
            onLaunchError("Razorpay തുറക്കാനായില്ല: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    fun dispatchRazorpaySuccess(
        razorpayPaymentId: String?,
        paymentDataOrderId: String?,
        signature: String?
    ) {
        val finalOrderId = paymentDataOrderId?.ifBlank { null } ?: activeOrderId
        val pid = razorpayPaymentId.orEmpty()
        val sig = signature.orEmpty()
        if (finalOrderId.isBlank() || pid.isBlank() || sig.isBlank()) {
            outcomeListener?.invoke(
                PaymentCheckoutOutcome.CancelledOrFailed(
                    code = -1,
                    message = "പേയ്‌മെന്റ് വിവരങ്ങൾ അപൂർണ്ണമാണ്. വീണ്ടും ശ്രമിക്കുക."
                )
            )
            return
        }
        outcomeListener?.invoke(
            PaymentCheckoutOutcome.RazorpaySuccess(
                orderId = finalOrderId,
                paymentId = pid,
                signature = sig
            )
        )
    }

    fun dispatchRazorpayFailure(code: Int, description: String?) {
        outcomeListener?.invoke(
            PaymentCheckoutOutcome.CancelledOrFailed(
                code = code,
                message = description?.ifBlank { null } ?: "പേയ്‌മെന്റ് റദ്ദാക്കപ്പെട്ടു അല്ലെങ്കിൽ പരാജയപ്പെട്ടു."
            )
        )
    }

    /**
     * Modular Play Store In-App Billing adapter so Google Play releases can route digital reports
     * cleanly through Play Billing while Direct APK builds use Razorpay ₹99 Checkout.
     */
    fun launchPlayBillingPurchase(
        activity: Activity,
        backendOrderId: String,
        onError: (String) -> Unit
    ) {
        activeOrderId = backendOrderId
        val purchasesUpdatedListener = PurchasesUpdatedListener { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && !purchases.isNullOrEmpty()) {
                val purchase = purchases.first()
                outcomeListener?.invoke(
                    PaymentCheckoutOutcome.PlayBillingSuccess(
                        orderId = backendOrderId,
                        purchaseToken = purchase.purchaseToken
                    )
                )
            } else {
                outcomeListener?.invoke(
                    PaymentCheckoutOutcome.CancelledOrFailed(
                        code = billingResult.responseCode,
                        message = billingResult.debugMessage.ifBlank { "Google Play Billing cancelled." }
                    )
                )
            }
        }

        val billingClient = BillingClient.newBuilder(activity)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()

        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    onError("Play Billing ലഭ്യമല്ല (${result.debugMessage}). Direct APK ആണെങ്കിൽ Razorpay ഉപയോഗിക്കുക.")
                    return
                }
                val productList = listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(PLAY_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
                val params = QueryProductDetailsParams.newBuilder()
                    .setProductList(productList)
                    .build()
                billingClient.queryProductDetailsAsync(params) { queryResult, productDetailsResult ->
                    val details = productDetailsResult.productDetailsList.firstOrNull()
                    if (queryResult.responseCode == BillingClient.BillingResponseCode.OK && details != null) {
                        val flowParams = BillingFlowParams.newBuilder()
                            .setProductDetailsParamsList(
                                listOf(
                                    BillingFlowParams.ProductDetailsParams.newBuilder()
                                        .setProductDetails(details)
                                        .build()
                                )
                            )
                            .build()
                        billingClient.launchBillingFlow(activity, flowParams)
                    } else {
                        onError("Play Console-ൽ '$PLAY_PRODUCT_ID' ഉൽപ്പന്നം കോൺഫിഗർ ചെയ്തിട്ടില്ല. Direct APK mode-ൽ Razorpay ₹99 ഉപയോഗിക്കുക.")
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                onError("Google Play Billing സേവനം വിച്ഛേദിക്കപ്പെട്ടു.")
            }
        })
    }
}
