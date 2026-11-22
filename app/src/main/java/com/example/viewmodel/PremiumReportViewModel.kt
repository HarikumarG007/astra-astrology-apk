package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.firebase.PremiumReportDoc
import com.example.firebase.PremiumReportRepository
import com.example.model.CompleteJathakamReport
import com.example.network.BackendReportSummary
import com.example.payment.DistributionBillingChannel
import com.example.payment.PaymentCheckoutOutcome
import com.example.payment.PaymentGatewayCoordinator
import com.example.util.JathakamPdfGenerator
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface ReportsUiState<out T> {
    data object Loading : ReportsUiState<Nothing>
    data class Success<T>(val data: T) : ReportsUiState<T>
    data class Error(val message: String) : ReportsUiState<Nothing>
}

sealed interface PremiumCheckoutUiState {
    data object Idle : PremiumCheckoutUiState
    data object CreatingOrder : PremiumCheckoutUiState
    data class AwaitingGateway(val orderId: String) : PremiumCheckoutUiState
    data object PaymentSuccessVerifying : PremiumCheckoutUiState
    data class PreparingReport(val reportId: String) : PremiumCheckoutUiState
    data class ReportReady(val reportId: String, val emailStatus: String) : PremiumCheckoutUiState
    data class Error(val message: String) : PremiumCheckoutUiState
}

class PremiumReportViewModel(
    private val repository: PremiumReportRepository,
    private val currentUserId: String
) : ViewModel() {

    val reportsState: StateFlow<ReportsUiState<List<PremiumReportDoc>>> =
        repository.observeUserReports(currentUserId)
            .map<List<PremiumReportDoc>, ReportsUiState<List<PremiumReportDoc>>> { ReportsUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing reports", rootError)
                emit(ReportsUiState.Error(rootError.message ?: "Failed to load reports"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = ReportsUiState.Loading
            )

    private val _backendReports = MutableStateFlow<List<BackendReportSummary>>(emptyList())
    val backendReports: StateFlow<List<BackendReportSummary>> = _backendReports.asStateFlow()

    private val _checkoutState = MutableStateFlow<PremiumCheckoutUiState>(PremiumCheckoutUiState.Idle)
    val checkoutState: StateFlow<PremiumCheckoutUiState> = _checkoutState.asStateFlow()

    private val _billingChannel = MutableStateFlow(DistributionBillingChannel.RAZORPAY_DIRECT_APK)
    val billingChannel: StateFlow<DistributionBillingChannel> = _billingChannel.asStateFlow()

    private val _activePreviewPdf = MutableStateFlow<Pair<String, List<Bitmap>>?>(null)
    val activePreviewPdf: StateFlow<Pair<String, List<Bitmap>>?> = _activePreviewPdf.asStateFlow()

    private val _downloadedPdfFile = MutableStateFlow<File?>(null)
    val downloadedPdfFile: StateFlow<File?> = _downloadedPdfFile.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var pendingReportPayload: CompleteJathakamReport? = null

    init {
        PaymentGatewayCoordinator.registerCheckoutCallback { outcome ->
            handleGatewayOutcome(outcome)
        }
        refreshBackendReports()
    }

    fun syncSignedInProfile(user: FirebaseUser) {
        if (user.uid != currentUserId) return
        viewModelScope.launch {
            repository.syncUserProfile(user)
            refreshBackendReports()
        }
    }

    fun selectBillingChannel(channel: DistributionBillingChannel) {
        _billingChannel.value = channel
    }

    fun refreshBackendReports() {
        viewModelScope.launch {
            repository.fetchMyReportsFromBackend()
                .onSuccess { list ->
                    _backendReports.value = list
                }
        }
    }

    fun startPremiumCheckout(
        activity: Activity?,
        user: FirebaseUser,
        jathakamReport: CompleteJathakamReport
    ) {
        if (activity == null) {
            _checkoutState.value = PremiumCheckoutUiState.Error("Activity ലഭ്യമല്ല. ദയവായി വീണ്ടും ശ്രമിക്കുക.")
            return
        }
        pendingReportPayload = jathakamReport
        _checkoutState.value = PremiumCheckoutUiState.CreatingOrder

        viewModelScope.launch {
            val channel = _billingChannel.value
            val orderRes = repository.createPaymentOrder(jathakamReport, channel.code)
            orderRes.onSuccess { order ->
                if (order.amountPaise != PremiumReportRepository.PREMIUM_REPORT_PRICE_PAISE ||
                    order.currency != PremiumReportRepository.PREMIUM_REPORT_CURRENCY
                ) {
                    _checkoutState.value = PremiumCheckoutUiState.Error("അസാധുവായ തുക (${order.amountPaise}). ₹99 മാത്രമേ അനുവദിക്കൂ.")
                    return@onSuccess
                }
                _checkoutState.value = PremiumCheckoutUiState.AwaitingGateway(order.orderId)
                if (channel == DistributionBillingChannel.RAZORPAY_DIRECT_APK) {
                    PaymentGatewayCoordinator.startRazorpayCheckout(
                        activity = activity,
                        orderId = order.orderId,
                        serverKeyId = order.razorpayKeyId,
                        customerName = user.displayName ?: jathakamReport.birthData.name,
                        customerEmail = user.email.orEmpty(),
                        onLaunchError = { err ->
                            _checkoutState.value = PremiumCheckoutUiState.Error(err)
                        }
                    )
                } else {
                    PaymentGatewayCoordinator.launchPlayBillingPurchase(
                        activity = activity,
                        backendOrderId = order.orderId,
                        onError = { err ->
                            _checkoutState.value = PremiumCheckoutUiState.Error(err)
                        }
                    )
                }
            }.onFailure { err ->
                _checkoutState.value = PremiumCheckoutUiState.Error(
                    err.localizedMessage ?: "സെർവറുമായി ബന്ധപ്പെടാനായില്ല. ബാക്കെൻഡ് URL & നെറ്റ്‌വർക്ക് പരിശോധിക്കുക."
                )
            }
        }
    }

    private fun handleGatewayOutcome(outcome: PaymentCheckoutOutcome) {
        val currentHoroscope = pendingReportPayload ?: return
        when (outcome) {
            is PaymentCheckoutOutcome.RazorpaySuccess -> {
                _checkoutState.value = PremiumCheckoutUiState.PaymentSuccessVerifying
                verifyAndGenerateOnServer(
                    orderId = outcome.orderId,
                    paymentId = outcome.paymentId,
                    signature = outcome.signature,
                    gateway = DistributionBillingChannel.RAZORPAY_DIRECT_APK.code,
                    purchaseToken = null,
                    report = currentHoroscope
                )
            }
            is PaymentCheckoutOutcome.PlayBillingSuccess -> {
                _checkoutState.value = PremiumCheckoutUiState.PaymentSuccessVerifying
                verifyAndGenerateOnServer(
                    orderId = outcome.orderId,
                    paymentId = "play_${outcome.purchaseToken.take(18)}",
                    signature = "play_billing_token",
                    gateway = DistributionBillingChannel.GOOGLE_PLAY_BILLING.code,
                    purchaseToken = outcome.purchaseToken,
                    report = currentHoroscope
                )
            }
            is PaymentCheckoutOutcome.CancelledOrFailed -> {
                _checkoutState.value = PremiumCheckoutUiState.Error(outcome.message)
            }
        }
    }

    private fun verifyAndGenerateOnServer(
        orderId: String,
        paymentId: String,
        signature: String,
        gateway: String,
        purchaseToken: String?,
        report: CompleteJathakamReport
    ) {
        viewModelScope.launch {
            val verifyRes = repository.verifyPaymentAndTriggerReport(
                orderId = orderId,
                paymentId = paymentId,
                signature = signature,
                gateway = gateway,
                purchaseToken = purchaseToken,
                report = report
            )
            verifyRes.onSuccess { resp ->
                if (resp.generationStatus == "READY") {
                    _checkoutState.value = PremiumCheckoutUiState.ReportReady(resp.reportId, resp.emailStatus)
                    refreshBackendReports()
                } else {
                    _checkoutState.value = PremiumCheckoutUiState.PreparingReport(resp.reportId)
                    pollUntilReportReady(resp.reportId)
                }
            }.onFailure { err ->
                _checkoutState.value = PremiumCheckoutUiState.Error(
                    err.localizedMessage ?: "പേയ്‌മെന്റ് സ്ഥിരീകരണം പരാജയപ്പെട്ടു."
                )
            }
        }
    }

    private suspend fun pollUntilReportReady(reportId: String) {
        repeat(20) {
            delay(2000L)
            val list = repository.fetchMyReportsFromBackend().getOrNull().orEmpty()
            _backendReports.value = list
            val match = list.firstOrNull { it.reportId == reportId }
            if (match != null && match.generationStatus == "READY") {
                _checkoutState.value = PremiumCheckoutUiState.ReportReady(reportId, match.emailStatus)
                return
            }
            if (match != null && match.generationStatus == "FAILED") {
                _checkoutState.value = PremiumCheckoutUiState.Error("PDF നിർമ്മാണത്തിൽ പിഴവുണ്ടായി. 'My Reports' വഴി വീണ്ടും ശ്രമിക്കുക.")
                return
            }
        }
        _checkoutState.value = PremiumCheckoutUiState.ReportReady(reportId, "PENDING")
    }

    fun viewReportPdf(context: Context, reportId: String, fallbackHoroscope: CompleteJathakamReport? = null) {
        viewModelScope.launch {
            _actionMessage.value = "PDF ലോഡ് ചെയ്യുന്നു..."
            val res = repository.downloadReportPdfToCache(context, reportId)
            val file = res.getOrNull() ?: if (fallbackHoroscope != null) {
                withContext(Dispatchers.IO) {
                    JathakamPdfGenerator.generatePdfFile(context, fallbackHoroscope, reportId)
                }
            } else null

            if (file != null && file.exists()) {
                _downloadedPdfFile.value = file
                val bitmaps = withContext(Dispatchers.IO) {
                    JathakamPdfGenerator.renderPdfPagesForPreview(file)
                }
                _activePreviewPdf.value = reportId to bitmaps
                _actionMessage.value = null
            } else {
                _actionMessage.value = res.exceptionOrNull()?.localizedMessage ?: "PDF തുറക്കാനായില്ല."
            }
        }
    }

    fun preparePdfForDownload(
        context: Context,
        reportId: String,
        onReadyToSave: (File) -> Unit
    ) {
        viewModelScope.launch {
            _actionMessage.value = "ഡൗൺലോഡിനായി PDF തയ്യാറാക്കുന്നു..."
            val res = repository.downloadReportPdfToCache(context, reportId)
            res.onSuccess { file ->
                _downloadedPdfFile.value = file
                _actionMessage.value = null
                onReadyToSave(file)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "PDF ഡൗൺലോഡ് ചെയ്യാനായില്ല."
            }
        }
    }

    fun resendReportEmail(reportId: String) {
        viewModelScope.launch {
            _actionMessage.value = "ഇമെയിൽ വീണ്ടും അയയ്ക്കുന്നു..."
            repository.resendEmail(reportId)
                .onSuccess { resp ->
                    _actionMessage.value = resp.message.ifBlank { "ഇമെയിൽ വിജയകരമായി അയച്ചു!" }
                    refreshBackendReports()
                }
                .onFailure { err ->
                    _actionMessage.value = err.localizedMessage ?: "ഇമെയിൽ അയയ്ക്കാനായില്ല."
                }
        }
    }

    fun closePreview() {
        _activePreviewPdf.value = null
    }

    fun resetCheckoutState() {
        _checkoutState.value = PremiumCheckoutUiState.Idle
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        PaymentGatewayCoordinator.unregisterCheckoutCallback()
    }

    companion object {
        private const val TAG = "PremiumReportVM"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
