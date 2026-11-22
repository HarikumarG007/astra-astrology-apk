package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.CompleteJathakamReport
import com.example.network.*
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class PremiumReportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val backend: AstraBackendService = AstraBackendClient.service
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    suspend fun syncUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "Astra User")
                .take(120)
                .ifBlank { "Astra User" }
            val safeEmail = (user.email ?: "user@example.com").take(200)
            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "fullName" to safeName,
                        "email" to safeEmail,
                        "emailVerified" to user.isEmailVerified,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "fullName" to safeName,
                        "email" to safeEmail,
                        "emailVerified" to user.isEmailVerified,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserReports(userId: String): Flow<List<PremiumReportDoc>> = flow {
        require(userId.isNotBlank()) { "userId must not be blank when observing reports" }
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user report observation." }
        val path = "users/$userId/reports"
        emitAll(
            db.collection("users").document(userId).collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PremiumReportDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordInitialOrderIntent(orderId: String, receipt: String, gateway: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeOrderId = orderId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val path = "users/$uid/payments/$safeOrderId"
        return try {
            db.collection("users").document(uid)
                .collection("payments").document(safeOrderId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "orderId" to safeOrderId,
                        "amountPaise" to 9900L,
                        "currency" to "INR",
                        "gateway" to gateway,
                        "paymentStatus" to "CREATED",
                        "receipt" to receipt.take(100),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPaymentOrder(
        report: CompleteJathakamReport,
        gateway: String
    ): Result<CreateOrderResponse> {
        return try {
            val token = AuthAccountManager.getIdToken()
                ?: return Result.failure(IllegalStateException("ദയവായി ആദ്യം Google അക്കൗണ്ട് വഴി ലോഗിൻ ചെയ്യുക."))
            val payload = AstraBackendClient.toApiPayload(report)
            val response = withContext(Dispatchers.IO) {
                backend.createOrder(
                    bearerToken = "Bearer $token",
                    request = CreateOrderRequest(
                        amountPaise = 9900,
                        currency = "INR",
                        gateway = gateway,
                        horoscope = payload
                    )
                )
            }
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                recordInitialOrderIntent(body.orderId, body.receipt, gateway)
                Result.success(body)
            } else {
                val errBody = response.errorBody()?.string().orEmpty()
                Result.failure(IllegalStateException("Order failed (${response.code()}): $errBody"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createPaymentOrder failed", e)
            Result.failure(e)
        }
    }

    suspend fun verifyPaymentAndTriggerReport(
        orderId: String,
        paymentId: String,
        signature: String,
        gateway: String,
        purchaseToken: String?,
        report: CompleteJathakamReport
    ): Result<VerifyPaymentResponse> {
        return try {
            val token = AuthAccountManager.getIdToken()
                ?: return Result.failure(IllegalStateException("Authentication expired. Please sign in again."))
            val payload = AstraBackendClient.toApiPayload(report)
            val response = withContext(Dispatchers.IO) {
                backend.verifyPayment(
                    bearerToken = "Bearer $token",
                    request = VerifyPaymentRequest(
                        orderId = orderId,
                        paymentId = paymentId,
                        signature = signature,
                        gateway = gateway,
                        purchaseToken = purchaseToken,
                        horoscope = payload
                    )
                )
            }
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.verified) Result.success(body)
                else Result.failure(IllegalStateException(body.message.ifBlank { "Payment signature verification failed." }))
            } else {
                val errBody = response.errorBody()?.string().orEmpty()
                Result.failure(IllegalStateException("Verification error (${response.code()}): $errBody"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "verifyPaymentAndTriggerReport failed", e)
            Result.failure(e)
        }
    }

    suspend fun fetchMyReportsFromBackend(): Result<List<BackendReportSummary>> {
        return try {
            val token = AuthAccountManager.getIdToken()
                ?: return Result.failure(IllegalStateException("Not authenticated"))
            val response = withContext(Dispatchers.IO) {
                backend.getMyReports("Bearer $token")
            }
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!.reports)
            } else {
                Result.failure(IllegalStateException("Failed to load reports (${response.code()})"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "fetchMyReportsFromBackend failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun downloadReportPdfToCache(context: Context, reportId: String): Result<File> {
        return try {
            val token = AuthAccountManager.getIdToken()
                ?: return Result.failure(IllegalStateException("Sign in required to download PDF"))
            val response = withContext(Dispatchers.IO) {
                backend.downloadReportPdf("Bearer $token", reportId)
            }
            if (response.isSuccessful && response.body() != null) {
                val outDir = File(context.cacheDir, "premium_reports").apply { mkdirs() }
                val safeName = reportId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val targetFile = File(outDir, "Astra_Report_${safeName}.pdf")
                withContext(Dispatchers.IO) {
                    response.body()!!.byteStream().use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                Result.success(targetFile)
            } else {
                Result.failure(IllegalStateException("PDF download error (${response.code()})"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "downloadReportPdfToCache failed", e)
            Result.failure(e)
        }
    }

    suspend fun resendEmail(reportId: String): Result<ResendEmailResponse> {
        return try {
            val token = AuthAccountManager.getIdToken()
                ?: return Result.failure(IllegalStateException("Sign in required"))
            val response = withContext(Dispatchers.IO) {
                backend.resendReportEmail("Bearer $token", ResendEmailRequest(reportId))
            }
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(IllegalStateException("Email resend failed (${response.code()})"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "PremiumReportRepo"
        const val PREMIUM_REPORT_PRICE_PAISE = 9900
        const val PREMIUM_REPORT_CURRENCY = "INR"
    }
}
