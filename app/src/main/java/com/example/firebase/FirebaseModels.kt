package com.example.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudHoroscopeDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val gender: String = "MALE",
    val birthDateFormatted: String = "",
    val birthTimeFormatted: String = "",
    val placeNameMalayalam: String = "",
    val placeNameEnglish: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val lagnaRashiMal: String = "",
    val chandraRashiMal: String = "",
    val nakshatraMal: String = "",
    val pada: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val paymentId: String? = null,
    val amountPaise: Long = 9900L,
    val currency: String = "INR",
    val gateway: String = "RAZORPAY",
    val paymentStatus: String = "CREATED",
    val receipt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumReportDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reportId: String = "",
    val orderId: String = "",
    val reportName: String = "പൂർണ്ണ ജാതക റിപ്പോർട്ട്",
    val userName: String = "",
    val horoscopeOwnerName: String = "",
    val birthDateFormatted: String = "",
    val birthTimeFormatted: String = "",
    val birthPlaceMalayalam: String = "",
    val recipientEmail: String = "",
    val amountPaise: Long = 9900L,
    val currency: String = "INR",
    val paymentStatus: String = "VERIFIED",
    val generationStatus: String = "QUEUED",
    val emailStatus: String = "PENDING",
    val storageKey: String = "",
    val pageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
