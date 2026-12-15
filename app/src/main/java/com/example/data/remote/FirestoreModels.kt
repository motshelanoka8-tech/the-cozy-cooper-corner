package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreCustomerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val defaultSuburb: String = "",
    val defaultAddress: String = "",
    val dietaryNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreOrder(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerName: String = "",
    val phone: String = "",
    val email: String = "",
    val fulfillmentType: String = "DELIVERY",
    val deliveryAddress: String = "",
    val suburb: String = "",
    val deliveryInstructions: String = "",
    val paymentMethod: String = "CARD_ON_DELIVERY",
    val orderNotes: String = "",
    val items: List<Map<String, Any?>> = emptyList(),
    val subtotalCents: Long = 0L,
    val deliveryFeeCents: Long = 0L,
    val totalCents: Long = 0L,
    val status: String = "RECEIVED",
    val estimatedMinutes: Long = 35L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val sortOrder: Long = 0L,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
